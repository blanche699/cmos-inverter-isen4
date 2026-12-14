#!/usr/bin/env python3
"""Carte STM32 simulee sur un pseudo-terminal (Linux), pour tester SerialLink sans materiel.
Ecrit le nom du port esclave (/dev/pts/N) sur la 1re ligne de stdout, puis :
  stdin "W <texte>"   -> envoie <texte>\\n a l'application (UTF-8)
  stdin "B <hex>"     -> envoie les octets bruts <hex> (sans fin de ligne ajoutee)
  stdin "HANGUP"      -> raccroche le terminal (debranchement USB : read() rend 0 au lieu d'une erreur)
  stdin "CLOSE"       -> ferme le maitre (simule un debranchement du cable) et quitte
  stdout "RX <ligne>" -> ligne recue de l'application (commande SET,... / MODE,...)
"""
import os, pty, sys, threading, tty

m, s = pty.openpty()
tty.setraw(s)
print(os.ttyname(s), flush=True)

def rx():
    buf = b""
    while True:
        try:
            d = os.read(m, 256)
        except OSError:
            return
        if not d:
            return
        buf += d
        while b"\n" in buf:
            line, buf = buf.split(b"\n", 1)
            print("RX " + line.decode("latin-1").rstrip("\r"), flush=True)

threading.Thread(target=rx, daemon=True).start()
for cmd in sys.stdin:
    cmd = cmd.rstrip("\n")
    if cmd.startswith("W "):
        os.write(m, cmd[2:].encode("utf-8") + b"\n")
    elif cmd.startswith("B "):
        os.write(m, bytes.fromhex(cmd[2:]))
    elif cmd == "HANGUP":
        # raccroche le terminal esclave (comme un cable USB debranche) : les read() suivants rendent 0 (fin de fichier)
        import fcntl
        fcntl.ioctl(s, 0x5437)   # TIOCVHANGUP
        print("HUNG", flush=True)
    elif cmd == "CLOSE":
        os.close(m)
        os.close(s)
        print("CLOSED", flush=True)
        break
