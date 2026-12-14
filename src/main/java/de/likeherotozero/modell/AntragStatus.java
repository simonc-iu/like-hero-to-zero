package de.likeherotozero.modell;

/**
 * Zustand eines Änderungsantrags im Freigabe-Workflow.
 * FREIGEGEBEN und ABGELEHNT sind Endzustände, ein abgeschlossener
 * Antrag wird nicht mehr verändert.
 */
public enum AntragStatus {
    EINGEREICHT,
    FREIGEGEBEN,
    ABGELEHNT
}
