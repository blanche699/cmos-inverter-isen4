package fr.isen.cmos;

import java.util.UUID;

/** Paramètres Bluetooth de la carte NUCLEO-WB55RG (exemple ST BLE_p2pServer). Voir PROTOCOLE.md. */
public final class BleConfig {
    private BleConfig() { }

    /** Préfixe du nom annoncé par la carte ("CMOS-WB55"). */
    public static final String NAME_PREFIX = "CMOS";

    public static final UUID SERVICE = UUID.fromString("0000fe40-cc7a-482a-984a-7f2ed5b3e58f");
    /** Caractéristique d'écriture : commandes de l'application vers la carte (SET,HIGH / SET,LOW / SET,POT). */
    public static final UUID CHAR_COMMAND = UUID.fromString("0000fe41-8e22-4541-9d4c-21edae82ed19");
    /** Caractéristique de notification : mesures de la carte ("CMOS,<vin_mV>[,<vout_mV>]"). */
    public static final UUID CHAR_MEASURE = UUID.fromString("0000fe42-8e22-4541-9d4c-21edae82ed19");
    /** Descripteur standard pour activer les notifications. */
    public static final UUID CCCD = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb");

    public static final long SCAN_TIMEOUT_MS = 10_000;
}
