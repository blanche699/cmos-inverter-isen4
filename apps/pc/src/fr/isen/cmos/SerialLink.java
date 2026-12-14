package fr.isen.cmos;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.function.Consumer;

/**
 * Liaison série sans bibliothèque externe.
 * Windows : le port est configuré avec la commande "mode", puis ouvert comme un fichier (\\.\COMx).
 * Linux / macOS : configuration avec "stty", puis ouverture de /dev/tty...
 * Le port peut être celui du ST-LINK (câble USB) ou celui d'une clé USB BLE servant de pont.
 */
public final class SerialLink implements Closeable {
    private final String port;
    private RandomAccessFile file;
    private Thread reader;
    private volatile boolean running;

    public SerialLink(String port) { this.port = port.trim(); }

    public static boolean isWindows() { return System.getProperty("os.name").toLowerCase().contains("win"); }

    public void open(int baud, Consumer<String> onLine, Consumer<String> onError) throws IOException, InterruptedException {
        String path;
        if (isWindows()) {
            String name = port.toUpperCase();
            Process p = new ProcessBuilder("cmd", "/c", "mode", name, "BAUD=" + baud, "PARITY=n", "DATA=8", "STOP=1", "to=off", "dtr=on")
                    .redirectErrorStream(true).start();
            String out = new String(p.getInputStream().readAllBytes(), consoleCharset());
            if (p.waitFor() != 0) throw new IOException("Impossible de configurer " + name + " (port absent ou déjà ouvert par un autre logiciel). Windows : " + out.trim());
            path = "\\\\.\\" + name;
        } else {
            path = port;
            Process p = new ProcessBuilder("stty", isMac() ? "-f" : "-F", path, String.valueOf(baud), "raw", "-echo")
                    .redirectErrorStream(true).start();
            p.waitFor();
        }
        file = new RandomAccessFile(path, "rw");
        running = true;
        reader = new Thread(() -> {
            StringBuilder sb = new StringBuilder();
            byte[] buf = new byte[256];
            try {
                while (running) {
                    int n = file.read(buf);
                    if (n < 0) break;
                    for (int i = 0; i < n; i++) {
                        char c = (char) (buf[i] & 0xFF);
                        if (c == '\n') { onLine.accept(sb.toString().trim()); sb.setLength(0); }
                        else if (c != '\r') sb.append(c);
                    }
                }
            } catch (IOException e) {
                if (running) onError.accept(e.getMessage());
            }
        }, "serial-reader");
        reader.setDaemon(true);
        reader.start();
    }

    /**
     * ANO-10 : la commande Windows « mode » écrit dans la page de code de la console (OEM : CP850 en français),
     * pas en UTF-8 ; sinon les accents s'affichent « p�riph�rique ».
     */
    static java.nio.charset.Charset consoleCharset() {
        for (String name : new String[] { System.getProperty("sun.stdout.encoding"), "IBM850", System.getProperty("native.encoding") }) {
            try { if (name != null) return java.nio.charset.Charset.forName(name); } catch (Exception ignored) { }
        }
        return java.nio.charset.Charset.defaultCharset();
    }

    private static boolean isMac() { return System.getProperty("os.name").toLowerCase().contains("mac"); }

    public synchronized void send(String line) throws IOException {
        if (file != null) file.write((line + "\n").getBytes(StandardCharsets.US_ASCII));
    }

    @Override public void close() {
        running = false;
        try { if (file != null) file.close(); } catch (IOException ignored) { }
        file = null;
    }
}
