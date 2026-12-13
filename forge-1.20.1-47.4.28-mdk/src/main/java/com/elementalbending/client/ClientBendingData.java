package com.elementalbending.client;

/** Seleccion actual del jugador (solo cliente). */
public final class ClientBendingData {
    public static int element = 0;
    public static int ability = 0;
    /** Tick de juego en el que cada habilidad vuelve a estar lista (solo para el HUD y el anti-spam). */
    public static final long[][] readyAt = new long[4][5];

    private ClientBendingData() {}
}
