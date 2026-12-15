package de.likeherotozero.modell;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft die Übergänge des Freigabe-Workflows an der Entität ohne
 * Datenbank: erlaubte Wechsel, Vier-Augen-Prinzip, Pflichtbegründung und
 * die Kopplung von Status und offen_kennung (I2, I3, I7).
 */
class AenderungsantragTest {

    private static final LocalDateTime JETZT = LocalDateTime.of(2026, 12, 13, 12, 0);

    private Land deutschland;
    private Benutzer wissenschaftlerin;
    private Benutzer herausgeber;
    private Aenderungsantrag antrag;

    @BeforeEach
    void vorbereiten() throws Exception {
        deutschland = new Land("DEU", "Germany", Gebietstyp.LAND);
        wissenschaftlerin = benutzerMitId(1L, "wissenschaft1");
        herausgeber = benutzerMitId(2L, "herausgabe1");
        antrag = new Aenderungsantrag(deutschland, 2023, new BigDecimal("580.1000"),
                new BigDecimal("575.0000"), "Studie XY", null, wissenschaftlerin, JETZT);
    }

    @Test
    void neuerAntragIstOffenMitKennung() {
        assertEquals(AntragStatus.EINGEREICHT, antrag.getStatus());
        assertEquals(1, antrag.getOffenKennung());
        assertTrue(antrag.istOffen());
    }

    @Test
    void freigebenSetztPersonUndLeertKennung() {
        antrag.freigeben(herausgeber, JETZT);
        assertEquals(AntragStatus.FREIGEGEBEN, antrag.getStatus());
        assertNull(antrag.getOffenKennung());
        assertEquals(herausgeber, antrag.getEntschiedenVon());
        assertFalse(antrag.isAutomatischUebernommen());
    }

    @Test
    void eigenenAntragFreigebenScheitert() {
        assertThrows(IllegalStateException.class, () -> antrag.freigeben(wissenschaftlerin, JETZT));
        assertTrue(antrag.istOffen());
    }

    @Test
    void eigenenAntragAblehnenScheitert() {
        assertThrows(IllegalStateException.class,
                () -> antrag.ablehnen(wissenschaftlerin, JETZT, "Grund"));
    }

    @Test
    void ablehnenOhneBegruendungScheitert() {
        assertThrows(IllegalStateException.class, () -> antrag.ablehnen(herausgeber, JETZT, "   "));
        assertTrue(antrag.istOffen());
    }

    @Test
    void abgeschlossenerAntragBleibtUnveraendert() {
        antrag.ablehnen(herausgeber, JETZT, "Quelle nicht nachvollziehbar");
        assertThrows(IllegalStateException.class, () -> antrag.freigeben(herausgeber, JETZT));
        assertEquals(AntragStatus.ABGELEHNT, antrag.getStatus());
    }

    @Test
    void entscheidungOhnePersonOderZeitpunktScheitert() {
        assertThrows(IllegalArgumentException.class, () -> antrag.freigeben(null, JETZT));
        assertThrows(IllegalArgumentException.class, () -> antrag.freigeben(herausgeber, null));
        assertTrue(antrag.istOffen());
    }

    @Test
    void erneuterImportMitGleichemWertAendertNichts() {
        Datenstand alt = new Datenstand("EN.GHG.CO2.MT.CE.AR5", "https://data.worldbank.org",
                "CC BY 4.0", JETZT.toLocalDate(), JETZT);
        Datenstand neu = new Datenstand("EN.GHG.CO2.MT.CE.AR5", "https://data.worldbank.org",
                "CC BY 4.0", JETZT.toLocalDate(), JETZT.plusDays(1));
        Emissionswert wert = new Emissionswert(deutschland, 2023);
        assertTrue(wert.uebernehmeAusImport(new BigDecimal("580.1000"), alt));
        assertFalse(wert.uebernehmeAusImport(new BigDecimal("580.10"), neu));
        assertEquals(alt, wert.getDatenstand());
        assertTrue(wert.uebernehmeAusImport(new BigDecimal("581.0000"), neu));
        assertEquals(neu, wert.getDatenstand());
    }

    @Test
    void automatischeUebernahmeOhnePerson() {
        antrag.automatischUebernehmen(JETZT);
        assertEquals(AntragStatus.FREIGEGEBEN, antrag.getStatus());
        assertTrue(antrag.isAutomatischUebernommen());
        assertNull(antrag.getEntschiedenVon());
        assertNull(antrag.getOffenKennung());
    }

    @Test
    void emissionswertUebernimmtNurFreigegebenenAntrag() {
        Emissionswert wert = new Emissionswert(deutschland, 2023);
        assertThrows(IllegalStateException.class, () -> wert.uebernehmeAusAntrag(antrag));

        antrag.freigeben(herausgeber, JETZT);
        wert.uebernehmeAusAntrag(antrag);
        assertEquals(Herkunft.BEITRAG, wert.getHerkunft());
        assertEquals(new BigDecimal("575.0000"), wert.getWertMt());
        assertNull(wert.getDatenstand());
    }

    @Test
    void emissionswertLehntAntragFuerAnderesJahrAb() {
        antrag.freigeben(herausgeber, JETZT);
        Emissionswert anderesJahr = new Emissionswert(deutschland, 2022);
        assertThrows(IllegalStateException.class, () -> anderesJahr.uebernehmeAusAntrag(antrag));
    }

    // Die ID vergibt sonst die Datenbank. Für den Test ohne Datenbank wird
    // sie per Reflexion gesetzt, damit die Entität keinen Setter braucht.
    private static Benutzer benutzerMitId(long id, String name) throws Exception {
        Benutzer b = new Benutzer(name, name, "hash");
        Field feld = Benutzer.class.getDeclaredField("id");
        feld.setAccessible(true);
        feld.set(b, id);
        return b;
    }
}
