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
    private volatile RandomAccessFile file;
    private volatile Thread reader;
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
            // NEW-05 : un nom de port faux ne doit pas créer un fichier ni afficher « Connecté »
            File dev = new File(path);
            if (!dev.exists() || dev.isFile() && !path.startsWith("/dev/"))
                throw new IOException("Port introuvable : " + path + " (exemple : /dev/ttyACM0)");
            Process p = new ProcessBuilder("stty", isMac() ? "-f" : "-F", path, String.valueOf(baud), "raw", "-echo")
                    .redirectErrorStream(true).start();
            String out = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            if (p.waitFor() != 0) throw new IOException("Impossible de configurer " + path + " : " + out.trim());
        }
        final RandomAccessFile f = new RandomAccessFile(path, "rw");
        file = f;
        running = true;
        reader = new Thread(() -> {
            // NEW-06 : chaque ligne est décodée en UTF-8 (et non octet par octet) ; longueur bornée (mauvais débit)
            ByteArrayOutputStream lineBuf = new ByteArrayOutputStream();
            byte[] buf = new byte[256];
            try {
                while (running) {
                    int n = f.read(buf);
                    if (n < 0) { if (running) onError.accept("fin de la liaison (carte débranchée ?)"); break; }
                    for (int i = 0; i < n && running; i++) {
                        byte b = buf[i];
                        if (b == '\n') {
                            String line = lineBuf.toString(StandardCharsets.UTF_8).trim();
                            lineBuf.reset();
                            if (running) onLine.accept(line);   // NEW-01 : plus rien n'est transmis après close()
                        } else if (b != '\r') {
                            if (lineBuf.size() < MAX_LINE) lineBuf.write(b);
                        }
                    }
                }
            } catch (IOException e) {
                if (running) onError.accept(e.getMessage());
            }
        }, "serial-reader");
        reader.setDaemon(true);
        reader.start();
    }

    /** Longueur maximale d'une ligne reçue (les messages du protocole font moins de 40 caractères). */
    static final int MAX_LINE = 256;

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
        RandomAccessFile f = file;
        if (f != null) f.write((line + "\n").getBytes(StandardCharsets.US_ASCII));
    }

    /** NEW-01 : arrête la lecture, libère le port et attend la fin du fil de lecture. */
    @Override public void close() {
        running = false;
        RandomAccessFile f = file;
        file = null;
        try { if (f != null) f.close(); } catch (IOException e) { System.err.println("Fermeture du port : " + e.getMessage()); }
        Thread t = reader;
        if (t != null && t != Thread.currentThread()) {
            t.interrupt();
            try { t.join(500); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        }
        reader = null;
    }

    public boolean isReaderAlive() { Thread t = reader; return t != null && t.isAlive(); }
}
