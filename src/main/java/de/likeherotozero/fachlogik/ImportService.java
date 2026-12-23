package de.likeherotozero.fachlogik;

import de.likeherotozero.modell.Datenstand;
import de.likeherotozero.modell.Emissionswert;
import de.likeherotozero.modell.Gebietstyp;
import de.likeherotozero.modell.Herkunft;
import de.likeherotozero.modell.Land;
import de.likeherotozero.persistenz.DatenstandDao;
import de.likeherotozero.persistenz.EmissionswertDao;
import de.likeherotozero.persistenz.LandDao;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.json.Json;
import jakarta.json.JsonArray;
import jakarta.json.JsonNumber;
import jakarta.json.JsonObject;
import jakarta.json.JsonReader;
import jakarta.json.JsonValue;
import jakarta.transaction.Transactional;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Liest die Rohdaten der Weltbank vom Klassenpfad und legt daraus Länder,
 * Aggregate und Jahreswerte an (03-datensatz.md, Abschnitt 7).
 *
 * Der ganze Import läuft in einer Transaktion. Bricht er ab, bleibt der
 * vorherige Stand vollständig erhalten. Freigegebene Beiträge aus der
 * Wissenschaft überschreibt er nicht (F6), weicht die Weltbank davon ab,
 * steht das als Warnung im Serverlog (E13).
 */
@ApplicationScoped
public class ImportService {

    private static final Logger LOG = Logger.getLogger(ImportService.class.getName());

    static final String INDIKATOR = "EN.GHG.CO2.MT.CE.AR5";
    static final String DATEI_INDIKATOR = "daten/weltbank_EN.GHG.CO2.MT.CE.AR5_2026-12-14.json";
    static final String DATEI_LAENDER = "daten/weltbank_laenderliste_2026-12-14.json";
    static final String QUELLE_URL = "https://data.worldbank.org/indicator/" + INDIKATOR;
    static final String LIZENZ = "World Bank, World Development Indicators, CC BY 4.0";

    /** Startoption für einen erneuten Import: -Dlikeherotozero.import.erzwingen=true */
    static final String OPTION_ERZWINGEN = "likeherotozero.import.erzwingen";

    /** Erstes Jahr, das das Schema zulässt (ck_emissionswert_werte). */
    static final int ERSTES_JAHR = 1970;

    /**
     * Nach mindestens so vielen verarbeiteten Werten wird der
     * Persistenzkontext geleert, jeweils zwischen zwei Ländern.
     */
    private static final int BLOCKGROESSE = 500;

    private static final String AGGREGAT_KENNUNG = "Aggregates";

    @Inject
    LandDao landDao;

    @Inject
    EmissionswertDao emissionswertDao;

    @Inject
    DatenstandDao datenstandDao;

    /** Import nur beim ersten Start oder wenn der Betrieb ihn erzwingt. */
    public boolean importNoetig() {
        if (Boolean.getBoolean(OPTION_ERZWINGEN)) {
            LOG.warning("Import erzwungen. Die Startoption " + OPTION_ERZWINGEN
                    + " nach dem Lauf wieder entfernen, sonst läuft er bei jedem Start");
            return true;
        }
        return datenstandDao.aktueller().isEmpty();
    }

    /** Führt den Import aus. IOException wird ungeprüft verpackt, damit zurückgerollt wird. */
    @Transactional
    public Datenstand importieren() {
        JsonArray indikator = lies(DATEI_INDIKATOR);
        JsonArray laenderliste = lies(DATEI_LAENDER);
        Protokoll protokoll = new Protokoll();

        Datenstand stand = datenstandAnlegen(indikator);
        Map<String, Map<Integer, JsonValue>> werteJeLand = werteNachLand(indikator, protokoll);
        laenderAbgleichen(werteJeLand, laenderliste);
        werteAbgleichen(werteJeLand, stand, protokoll);
        return abschliessen(stand, protokoll);
    }

    /** Schritt 1: Datenstand anlegen. Stand der Quelle ist "lastupdated" im Kopf. */
    private Datenstand datenstandAnlegen(JsonArray indikator) {
        LocalDate standQuelle = LocalDate.parse(
                indikator.getJsonObject(0).getString("lastupdated"));
        return datenstandDao.speichern(new Datenstand(INDIKATOR, QUELLE_URL, LIZENZ,
                standQuelle, LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS)));
    }

    /**
     * Schritt 2: Sätze nach Land gruppieren. Einträge ohne ISO3-Code sind
     * Einkommensgruppen ohne Schlüssel und werden nicht angelegt.
     */
    private Map<String, Map<Integer, JsonValue>> werteNachLand(JsonArray indikator,
                                                              Protokoll protokoll) {
        Map<String, Map<Integer, JsonValue>> werteJeLand = new LinkedHashMap<>();
        for (JsonValue v : indikator.getJsonArray(1)) {
            JsonObject satz = v.asJsonObject();
            protokoll.gelesen++;
            String iso3 = satz.getString("countryiso3code", "");
            if (iso3.isBlank()) {
                protokoll.ohneIso3++;
                continue;
            }
            werteJeLand.computeIfAbsent(iso3, k -> new HashMap<>())
                    .put(Integer.parseInt(satz.getString("date")), satz.get("value"));
        }
        return werteJeLand;
    }

    /**
     * Schritt 3: Länder und Aggregate anlegen oder aktualisieren. Nur
     * Einträge, die im Indikator vorkommen (217 Länder, 44 Aggregate).
     */
    private void laenderAbgleichen(Map<String, Map<Integer, JsonValue>> werteJeLand,
                                   JsonArray laenderliste) {
        Map<String, JsonObject> eintraege = new HashMap<>();
        for (JsonValue v : laenderliste.getJsonArray(1)) {
            JsonObject eintrag = v.asJsonObject();
            eintraege.put(eintrag.getString("id"), eintrag);
        }
        for (String iso3 : werteJeLand.keySet()) {
            JsonObject eintrag = eintraege.get(iso3);
            if (eintrag == null) {
                throw new IllegalStateException("Land fehlt in der Länderliste: " + iso3);
            }
            landAnlegenOderAktualisieren(iso3, eintrag);
        }
        emissionswertDao.schreibenUndLeeren();
    }

    private void landAnlegenOderAktualisieren(String iso3, JsonObject eintrag) {
        boolean aggregat = AGGREGAT_KENNUNG.equals(text(eintrag.getJsonObject("region")));
        Gebietstyp typ = aggregat ? Gebietstyp.AGGREGAT : Gebietstyp.LAND;
        String nameEn = eintrag.getString("name").trim();
        String iso2 = eintrag.getString("iso2Code", "").trim();

        Land vorhanden = landDao.finde(iso3).orElse(null);
        Land land = vorhanden != null ? vorhanden : new Land(iso3, nameEn, typ);
        land.setIso2(iso2.isEmpty() ? null : iso2);
        land.setNameEn(nameEn);
        land.setGebietstyp(typ);
        land.setNameDe(aggregat ? null : deutscherName(iso2));
        land.setRegion(aggregat ? null : text(eintrag.getJsonObject("region")));
        land.setEinkommensgruppe(aggregat ? null : text(eintrag.getJsonObject("incomeLevel")));
        // Ein gefundenes Land ist verwaltet, Änderungen schreibt JPA selbst.
        if (vorhanden == null) {
            landDao.speichern(land);
        }
    }

    /**
     * Schritt 4: Jahreswerte. Je Land werden die vorhandenen Werte einmal
     * geladen statt jeden Wert einzeln abzufragen. Geleert wird nur zwischen
     * zwei Ländern, weil danach Land und geladene Werte nicht mehr verwaltet
     * wären.
     */
    private void werteAbgleichen(Map<String, Map<Integer, JsonValue>> werteJeLand,
                                 Datenstand stand, Protokoll protokoll) {
        int seitLeeren = 0;
        for (Map.Entry<String, Map<Integer, JsonValue>> landWerte : werteJeLand.entrySet()) {
            Land land = landDao.finde(landWerte.getKey()).orElseThrow();
            Map<Integer, Emissionswert> vorhanden = new HashMap<>();
            for (Emissionswert e : emissionswertDao.alleVon(land)) {
                vorhanden.put(e.getJahr(), e);
            }
            for (Map.Entry<Integer, JsonValue> jahrWert : landWerte.getValue().entrySet()) {
                wertAbgleichen(land, jahrWert.getKey(), jahrWert.getValue(),
                        vorhanden.get(jahrWert.getKey()), stand, protokoll);
                seitLeeren++;
            }
            if (seitLeeren >= BLOCKGROESSE) {
                emissionswertDao.schreibenUndLeeren();
                seitLeeren = 0;
            }
        }
    }

    private void wertAbgleichen(Land land, int jahr, JsonValue roh, Emissionswert vorhanden,
                                Datenstand stand, Protokoll protokoll) {
        if (roh == null || roh.getValueType() != JsonValue.ValueType.NUMBER) {
            // Ein früher importierter Wert bleibt erhalten, wird aber gezählt,
            // damit er sich von einem nie vorhandenen Wert unterscheiden lässt.
            if (vorhanden != null) {
                protokoll.leerAberVorhanden++;
            } else {
                protokoll.leer++;
            }
            return;
        }
        if (jahr < ERSTES_JAHR) {
            // Heute hat die Quelle vor 1970 keine Werte. Kommt doch einer,
            // wird er übersprungen statt den ganzen Import abzubrechen.
            protokoll.vorErstemJahr++;
            return;
        }
        // kaufmännisch auf vier Nachkommastellen (N-15)
        BigDecimal wert = ((JsonNumber) roh).bigDecimalValue().setScale(4, RoundingMode.HALF_UP);
        protokoll.mitWert++;

        if (vorhanden == null) {
            Emissionswert neu = new Emissionswert(land, jahr);
            neu.uebernehmeAusImport(wert, stand);
            emissionswertDao.speichern(neu);
            protokoll.angelegt++;
        } else if (vorhanden.getHerkunft() == Herkunft.BEITRAG) {
            protokoll.beitragBehalten++;
            if (vorhanden.getWertMt().compareTo(wert) != 0) {
                LOG.warning(() -> "Beitrag behalten, Weltbank weicht ab: " + land.getIso3() + " "
                        + jahr + ", Beitrag " + vorhanden.getWertMt().toPlainString()
                        + " Mt, Weltbank " + wert.toPlainString() + " Mt");
            }
        } else if (vorhanden.uebernehmeAusImport(wert, stand)) {
            protokoll.aktualisiert++;
        } else {
            protokoll.unveraendert++;
        }
    }

    /**
     * Schritt 5: Anzahl festhalten und mit flush() noch hier schreiben. So
     * fallen Datenbankfehler im Import auf und nicht erst beim Festschreiben.
     */
    private Datenstand abschliessen(Datenstand stand, Protokoll protokoll) {
        stand.setAnzahlWerte(protokoll.mitWert);
        Datenstand gespeichert = datenstandDao.speichern(stand);
        emissionswertDao.schreibenUndLeeren();
        LOG.info(() -> "Import geschrieben, wird festgeschrieben: " + protokoll);
        return gespeichert;
    }

    /**
     * Deutscher Name aus der ISO-3166-Zuordnung der Java-Plattform (E17).
     * Kennt Java den Code nicht, liefert es den Code selbst zurück. Dann
     * bleibt der Name leer und die Anzeige nutzt den englischen Namen.
     */
    static String deutscherName(String iso2) {
        if (iso2 == null || iso2.isBlank()) {
            return null;
        }
        String name = Locale.of("", iso2).getDisplayCountry(Locale.GERMAN);
        return name.isBlank() || name.equalsIgnoreCase(iso2) ? null : name;
    }

    /**
     * Wert eines Unterobjekts wie {"id":"ECS","value":"Europe & Central Asia"},
     * ohne Leerzeichen am Rand.
     */
    private static String text(JsonObject teil) {
        if (teil == null) {
            return null;
        }
        String wert = teil.getString("value", "").trim();
        return wert.isEmpty() ? null : wert;
    }

    /**
     * Eine API-Antwort ist ein Feld aus Kopf und Sätzen: [ {…}, [ … ] ].
     * Der Kopf muss eine einzige Seite mit allen Sätzen melden. Sonst wurde
     * die Datei mit zu kleinem per_page abgerufen und wäre unvollständig.
     */
    static JsonArray lies(String pfad) {
        InputStream ein = ImportService.class.getClassLoader().getResourceAsStream(pfad);
        if (ein == null) {
            throw new IllegalStateException("Rohdatei fehlt auf dem Klassenpfad: " + pfad);
        }
        JsonArray antwort;
        try (ein; JsonReader leser = Json.createReader(ein)) {
            antwort = leser.readArray();
        } catch (IOException e) {
            throw new UncheckedIOException("Rohdatei nicht lesbar: " + pfad, e);
        }
        JsonObject kopf = antwort.getJsonObject(0);
        int saetze = antwort.getJsonArray(1).size();
        if (kopf.getInt("pages") != 1 || kopf.getInt("total") != saetze) {
            throw new IllegalStateException("Rohdatei unvollständig: " + pfad
                    + " (Seiten " + kopf.getInt("pages") + ", gemeldet " + kopf.getInt("total")
                    + ", enthalten " + saetze + ")");
        }
        return antwort;
    }

    /** Zählt für das Protokoll im Serverlog. */
    private static final class Protokoll {
        int gelesen;
        int ohneIso3;
        int leer;
        int leerAberVorhanden;
        int vorErstemJahr;
        int mitWert;
        int angelegt;
        int aktualisiert;
        int unveraendert;
        int beitragBehalten;

        @Override
        public String toString() {
            return gelesen + " gelesen, " + mitWert + " mit Wert (" + angelegt + " angelegt, "
                    + aktualisiert + " aktualisiert, " + unveraendert + " unverändert, "
                    + beitragBehalten + " Beiträge behalten), " + leer + " leer, "
                    + leerAberVorhanden + " leer bei vorhandenem Wert, " + vorErstemJahr
                    + " vor " + ERSTES_JAHR + ", " + ohneIso3 + " ohne ISO3-Code";
        }
    }
}
