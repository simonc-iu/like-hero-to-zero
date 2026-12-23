package de.likeherotozero.fachlogik;

import de.likeherotozero.modell.Datenstand;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ein gescheiterter Import darf den Start nicht abbrechen
 * (06-architektur.md, Transaktionsgrenzen beim Start).
 */
class AnwendungsStartTest {

    private boolean importAufgerufen;

    @Test
    void startWirftNichtWennDerImportScheitert() {
        AnwendungsStart start = new AnwendungsStart();
        start.importService = new ImportService() {
            @Override
            public boolean importNoetig() {
                return true;
            }

            @Override
            public Datenstand importieren() {
                importAufgerufen = true;
                throw new IllegalStateException("Testfehler im Import");
            }
        };
        assertDoesNotThrow(() -> start.beimStart(new Object()));
        assertTrue(importAufgerufen);
    }
}
