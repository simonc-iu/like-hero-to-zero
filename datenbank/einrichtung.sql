-- Einrichtung von Datenbank und Anwendungsbenutzer für Like Hero To Zero.
-- Einmalig von Hand mit Administratorrechten ausführen, zum Beispiel:
--   sudo mariadb < datenbank/einrichtung.sql
-- Vorher den Platzhalter HIER_EIGENES_PASSWORT durch ein eigenes Passwort
-- ersetzen. Das Passwort gehört nicht ins Repository.

CREATE DATABASE IF NOT EXISTS likeherotozero
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

-- Die Anwendung verbindet sich nur lokal. Gibt es den Benutzer schon,
-- ändert diese Zeile sein Passwort nicht. Ein neues Passwort setzt dann:
--   ALTER USER 'likeherotozero_app'@'localhost' IDENTIFIED BY '...';
CREATE USER IF NOT EXISTS 'likeherotozero_app'@'localhost'
    IDENTIFIED BY 'HIER_EIGENES_PASSWORT';

-- Nur die Rechte, die die Anwendung braucht. DELETE fehlt bewusst, weil
-- kein Ablauf Datensätze löscht (Anträge werden abgelehnt, Konten gesperrt,
-- Werte überschrieben). Tabellen legt schema.sql mit Administratorrechten an.
-- Die Rechte gelten für die ganze Datenbank. Rechte je Tabelle wären
-- enger (rolle bräuchte nur SELECT), bringen im Prototyp mit einem
-- einzigen Anwendungsbenutzer aber keinen zusätzlichen Schutz.
-- Zuerst alle Rechte entziehen, damit auch ein schon vorhandener Benutzer
-- danach wirklich nur diese drei Rechte hat.
REVOKE ALL PRIVILEGES, GRANT OPTION FROM 'likeherotozero_app'@'localhost';
GRANT SELECT, INSERT, UPDATE ON likeherotozero.* TO 'likeherotozero_app'@'localhost';
