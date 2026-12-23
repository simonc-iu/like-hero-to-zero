package de.likeherotozero.fachlogik;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Deutsche Ländernamen aus der ISO-3166-Zuordnung der Java-Plattform (E17).
 * Unbekannte Codes fallen auf den englischen Namen zurück, der Import
 * speichert dann keinen deutschen Namen.
 */
class ImportServiceTest {

    @Test
    void bekannterCodeLiefertDeutschenNamen() {
        assertEquals("Deutschland", ImportService.deutscherName("DE"));
        assertEquals("Türkei", ImportService.deutscherName("TR"));
    }

    @Test
    void unbekannterCodeLiefertKeinenNamen() {
        // JG: Kanalinseln, ein Code der Weltbank ohne ISO-3166-Eintrag
        assertNull(ImportService.deutscherName("JG"));
    }

    @Test
    void leererCodeLiefertKeinenNamen() {
        assertNull(ImportService.deutscherName(""));
        assertNull(ImportService.deutscherName(null));
    }
}
