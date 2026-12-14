package de.likeherotozero.modell;

/**
 * Woher ein veröffentlichter Emissionswert stammt (I1).
 */
public enum Herkunft {
    /** aus dem Import des Weltbank-Datensatzes */
    IMPORT,
    /** aus einem freigegebenen oder automatisch übernommenen Änderungsantrag */
    BEITRAG
}
