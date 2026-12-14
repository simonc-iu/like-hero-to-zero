-- Tabellen für Like Hero To Zero (MariaDB 10.11).
-- Mit Administratorrechten nach einrichtung.sql ausführen:
--   sudo mariadb likeherotozero < datenbank/schema.sql
-- Grundlage ist das Datenmodell im Konzept. Die Regeln I1 bis I8 stehen dort.
-- Die Regeln, die sich innerhalb einer Zeile prüfen lassen, sichert die
-- Datenbank zusätzlich über CHECK ab. Die übrigen prüft der Dienst.

-- Länder und Aggregate laut Weltbank, Schlüssel ist der ISO3-Code.
CREATE TABLE land (
    iso3             VARCHAR(3)   NOT NULL,
    iso2             VARCHAR(2)   NULL,
    name_de          VARCHAR(100) NULL,
    name_en          VARCHAR(100) NOT NULL,
    gebietstyp       VARCHAR(10)  NOT NULL,
    region           VARCHAR(60)  NULL,
    einkommensgruppe VARCHAR(60)  NULL,
    CONSTRAINT pk_land PRIMARY KEY (iso3),
    CONSTRAINT ck_land_gebietstyp CHECK (gebietstyp IN ('LAND', 'AGGREGAT'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- Ein Import des Weltbank-Datensatzes mit Stand und Lizenz.
CREATE TABLE datenstand (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    indikator     VARCHAR(40)  NOT NULL,
    quelle_url    VARCHAR(255) NOT NULL,
    lizenz        VARCHAR(100) NOT NULL,
    stand_quelle  DATE         NOT NULL,
    importiert_am DATETIME     NOT NULL,
    anzahl_werte  INT          NOT NULL,
    CONSTRAINT pk_datenstand PRIMARY KEY (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- Konten. Nur der gesalzene Hash, nie das Passwort (N-02, N-07).
CREATE TABLE benutzer (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    benutzername  VARCHAR(50)  NOT NULL,
    anzeigename   VARCHAR(100) NOT NULL,
    passwort_hash VARCHAR(255) NOT NULL,
    aktiv         BOOLEAN      NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_benutzer PRIMARY KEY (id),
    CONSTRAINT uk_benutzer_benutzername UNIQUE (benutzername)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE rolle (
    name VARCHAR(20) NOT NULL,
    CONSTRAINT pk_rolle PRIMARY KEY (name)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- Auflösung der n:m-Beziehung zwischen Benutzer und Rolle.
CREATE TABLE benutzer_rolle (
    benutzer_id BIGINT      NOT NULL,
    rolle_name  VARCHAR(20) NOT NULL,
    CONSTRAINT pk_benutzer_rolle PRIMARY KEY (benutzer_id, rolle_name),
    CONSTRAINT fk_benutzer_rolle_benutzer FOREIGN KEY (benutzer_id) REFERENCES benutzer (id),
    CONSTRAINT fk_benutzer_rolle_rolle FOREIGN KEY (rolle_name) REFERENCES rolle (name)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- Eingereichte neue oder korrigierte Werte mit Prüfstatus.
CREATE TABLE aenderungsantrag (
    id                      BIGINT        NOT NULL AUTO_INCREMENT,
    land_iso3               VARCHAR(3)    NOT NULL,
    jahr                    INT           NOT NULL,
    alter_wert              DECIMAL(12,4) NULL,
    neuer_wert              DECIMAL(12,4) NOT NULL,
    quelle                  VARCHAR(500)  NOT NULL,
    begruendung             VARCHAR(2000) NULL,
    status                  VARCHAR(12)   NOT NULL,
    offen_kennung           INT           NULL,
    automatisch_uebernommen BOOLEAN       NOT NULL DEFAULT FALSE,
    eingereicht_von         BIGINT        NOT NULL,
    eingereicht_am          DATETIME      NOT NULL,
    entschieden_von         BIGINT        NULL,
    entschieden_am          DATETIME      NULL,
    entscheidungskommentar  VARCHAR(1000) NULL,
    version                 INT           NOT NULL DEFAULT 0,
    CONSTRAINT pk_aenderungsantrag PRIMARY KEY (id),
    CONSTRAINT fk_antrag_land FOREIGN KEY (land_iso3) REFERENCES land (iso3),
    CONSTRAINT fk_antrag_eingereicht_von FOREIGN KEY (eingereicht_von) REFERENCES benutzer (id),
    CONSTRAINT fk_antrag_entschieden_von FOREIGN KEY (entschieden_von) REFERENCES benutzer (id),
    -- I7: höchstens ein offener Antrag je Land und Jahr. Leere Werte in
    -- offen_kennung dürfen beliebig oft vorkommen.
    CONSTRAINT uk_antrag_offen UNIQUE (land_iso3, jahr, offen_kennung),
    CONSTRAINT ck_antrag_status CHECK (status IN ('EINGEREICHT', 'FREIGEGEBEN', 'ABGELEHNT')),
    -- offen_kennung ist genau bei EINGEREICHT 1, sonst leer (I7). Das
    -- IS NOT NULL ist nötig: Ohne es ergäbe ein leerer Wert "unbekannt",
    -- und eine CHECK-Bedingung weist "unbekannt" nicht ab.
    CONSTRAINT ck_antrag_offen_kennung CHECK (
        (status = 'EINGEREICHT' AND offen_kennung IS NOT NULL AND offen_kennung = 1)
        OR (status <> 'EINGEREICHT' AND offen_kennung IS NULL)),
    -- Quelle ist Pflicht und darf nicht nur aus Leerzeichen bestehen.
    CONSTRAINT ck_antrag_quelle CHECK (TRIM(quelle) <> ''),
    -- I4, Obergrenze des Jahres prüft die Anwendung, weil CHECK kein
    -- aktuelles Datum kennt.
    CONSTRAINT ck_antrag_werte CHECK (
        jahr >= 1970 AND neuer_wert >= 0 AND (alter_wert IS NULL OR alter_wert >= 0)),
    -- I2: Entscheidungsfelder passend zum Status.
    CONSTRAINT ck_antrag_entscheidung CHECK (
        (status = 'EINGEREICHT' AND entschieden_von IS NULL AND entschieden_am IS NULL
            AND automatisch_uebernommen = FALSE)
        OR (status = 'FREIGEGEBEN' AND automatisch_uebernommen = TRUE
            AND entschieden_von IS NULL AND entschieden_am IS NOT NULL)
        OR (status = 'FREIGEGEBEN' AND automatisch_uebernommen = FALSE
            AND entschieden_von IS NOT NULL AND entschieden_am IS NOT NULL)
        OR (status = 'ABGELEHNT' AND automatisch_uebernommen = FALSE
            AND entschieden_von IS NOT NULL AND entschieden_am IS NOT NULL
            AND entscheidungskommentar IS NOT NULL
            AND TRIM(entscheidungskommentar) <> '')),
    -- I3: Vier-Augen-Prinzip.
    CONSTRAINT ck_antrag_vier_augen CHECK (
        entschieden_von IS NULL OR entschieden_von <> eingereicht_von)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- Veröffentlichter Wert eines Landes in einem Jahr, Einheit Mt CO2e.
CREATE TABLE emissionswert (
    id            BIGINT        NOT NULL AUTO_INCREMENT,
    land_iso3     VARCHAR(3)    NOT NULL,
    jahr          INT           NOT NULL,
    wert_mt       DECIMAL(12,4) NOT NULL,
    herkunft      VARCHAR(10)   NOT NULL,
    datenstand_id BIGINT        NULL,
    antrag_id     BIGINT        NULL,
    geaendert_am  DATETIME      NOT NULL,
    version       INT           NOT NULL DEFAULT 0,
    CONSTRAINT pk_emissionswert PRIMARY KEY (id),
    CONSTRAINT uk_emissionswert_land_jahr UNIQUE (land_iso3, jahr),
    -- 0..1 zu 0..1: ein Antrag ist höchstens für einen Wert der letzte.
    CONSTRAINT uk_emissionswert_antrag UNIQUE (antrag_id),
    CONSTRAINT fk_emissionswert_land FOREIGN KEY (land_iso3) REFERENCES land (iso3),
    CONSTRAINT fk_emissionswert_datenstand FOREIGN KEY (datenstand_id) REFERENCES datenstand (id),
    CONSTRAINT fk_emissionswert_antrag FOREIGN KEY (antrag_id) REFERENCES aenderungsantrag (id),
    CONSTRAINT ck_emissionswert_werte CHECK (jahr >= 1970 AND wert_mt >= 0),
    -- I1: genau eine Herkunft, passend belegt.
    CONSTRAINT ck_emissionswert_herkunft CHECK (
        (herkunft = 'IMPORT' AND datenstand_id IS NOT NULL AND antrag_id IS NULL)
        OR (herkunft = 'BEITRAG' AND antrag_id IS NOT NULL AND datenstand_id IS NULL))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- Die beiden festen Rollen.
INSERT INTO rolle (name) VALUES ('WISSENSCHAFT'), ('HERAUSGABE');
