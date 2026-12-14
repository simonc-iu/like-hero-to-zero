package de.likeherotozero.modell;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Ein Import des Weltbank-Datensatzes. Belegt Indikator, Quelle, Lizenz
 * und Stand für die Namensnennung und die Aktualitätsanzeige auf jeder
 * Länderansicht.
 */
@Entity
@Table(name = "datenstand")
public class Datenstand implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @NotBlank
    @Size(max = 40)
    @Column(name = "indikator", length = 40, nullable = false)
    private String indikator;

    @NotBlank
    @Size(max = 255)
    @Column(name = "quelle_url", length = 255, nullable = false)
    private String quelleUrl;

    @NotBlank
    @Size(max = 100)
    @Column(name = "lizenz", length = 100, nullable = false)
    private String lizenz;

    /** Stand der Daten laut Weltbank. */
    @NotNull
    @Column(name = "stand_quelle", nullable = false)
    private LocalDate standQuelle;

    /** Zeitpunkt, zu dem dieser Import gelaufen ist. */
    @NotNull
    @Column(name = "importiert_am", nullable = false)
    private LocalDateTime importiertAm;

    @PositiveOrZero
    @Column(name = "anzahl_werte", nullable = false)
    private int anzahlWerte;

    /** Für JPA. */
    protected Datenstand() {
    }

    public Datenstand(String indikator, String quelleUrl, String lizenz,
                      LocalDate standQuelle, LocalDateTime importiertAm) {
        this.indikator = indikator;
        this.quelleUrl = quelleUrl;
        this.lizenz = lizenz;
        this.standQuelle = standQuelle;
        this.importiertAm = importiertAm;
    }

    public Long getId() {
        return id;
    }

    public String getIndikator() {
        return indikator;
    }

    public String getQuelleUrl() {
        return quelleUrl;
    }

    public String getLizenz() {
        return lizenz;
    }

    public LocalDate getStandQuelle() {
        return standQuelle;
    }

    public LocalDateTime getImportiertAm() {
        return importiertAm;
    }

    public int getAnzahlWerte() {
        return anzahlWerte;
    }

    /** Wird am Ende des Imports gesetzt (Importnachweis). */
    public void setAnzahlWerte(int anzahlWerte) {
        this.anzahlWerte = anzahlWerte;
    }

    @Override
    public String toString() {
        return "Datenstand[" + id + ", " + indikator + ", " + standQuelle + "]";
    }
}
