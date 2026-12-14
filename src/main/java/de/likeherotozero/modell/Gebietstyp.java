package de.likeherotozero.modell;

/**
 * Art eines Eintrags in der Länderliste der Weltbank (E11).
 * Nur Einträge vom Typ LAND sind für Anträge wählbar (I5).
 */
public enum Gebietstyp {
    /** einzelne Ökonomie, zum Beispiel Deutschland */
    LAND,
    /** Zusammenfassung mehrerer Ökonomien, zum Beispiel Welt oder EU */
    AGGREGAT
}
