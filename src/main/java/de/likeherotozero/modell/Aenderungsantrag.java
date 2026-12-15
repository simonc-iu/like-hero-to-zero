package de.likeherotozero.modell;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Eingereichter neuer oder korrigierter Wert mit Prüfstatus. Ein Antrag
 * durchläuft den Freigabe-Workflow und ist danach unveränderlich. Alle
 * Anträge zu einem Land und Jahr bilden zusammen die Änderungshistorie
 * dieses Werts (E16).
 *
 * Den Status ändern nur die drei Übergänge freigeben, ablehnen und
 * automatischUebernehmen. Sie lassen nur die Wechsel des Zustandsautomaten
 * im Konzept zu. Der Dienst prüft die Regeln vorher und meldet Verstöße
 * verständlich, die Prüfungen hier sind die letzte Absicherung.
 */
@Entity
@Table(name = "aenderungsantrag",
        uniqueConstraints = @UniqueConstraint(name = "uk_antrag_offen",
                columnNames = {"land_iso3", "jahr", "offen_kennung"}))
public class Aenderungsantrag implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "land_iso3", nullable = false)
    private Land land;

    // Die Obergrenze (aktuelles Jahr) prüft der Dienst, weil eine
    // Annotation kein festes Jahr enthalten soll (I4, N-15).
    @Min(1970)
    @Column(name = "jahr", nullable = false)
    private int jahr;

    /** Wert zum Zeitpunkt der Einreichung, leer wenn es noch keinen gab. */
    @DecimalMin("0")
    @Digits(integer = 8, fraction = 4)
    @Column(name = "alter_wert", precision = 12, scale = 4)
    private BigDecimal alterWert;

    @NotNull
    @DecimalMin("0")
    @Digits(integer = 8, fraction = 4)
    @Column(name = "neuer_wert", precision = 12, scale = 4, nullable = false)
    private BigDecimal neuerWert;

    /** Beleg aus der Forschung, Pflicht. */
    @NotBlank
    @Size(max = 500)
    @Column(name = "quelle", length = 500, nullable = false)
    private String quelle;

    @Size(max = 2000)
    @Column(name = "begruendung", length = 2000)
    private String begruendung;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 12, nullable = false)
    private AntragStatus status;

    // Genau bei EINGEREICHT 1, sonst leer. Trägt die Eindeutigkeit
    // "höchstens ein offener Antrag je Land und Jahr" (I7). Wird nur
    // zusammen mit dem Status gesetzt, damit beide immer zusammenpassen.
    @Column(name = "offen_kennung")
    private Integer offenKennung;

    @Column(name = "automatisch_uebernommen", nullable = false)
    private boolean automatischUebernommen;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "eingereicht_von", nullable = false)
    private Benutzer eingereichtVon;

    @NotNull
    @Column(name = "eingereicht_am", nullable = false)
    private LocalDateTime eingereichtAm;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "entschieden_von")
    private Benutzer entschiedenVon;

    @Column(name = "entschieden_am")
    private LocalDateTime entschiedenAm;

    @Size(max = 1000)
    @Column(name = "entscheidungskommentar", length = 1000)
    private String entscheidungskommentar;

    // Optimistische Sperre: verhindert, dass zwei Herausgeber:innen
    // denselben Antrag gleichzeitig entscheiden (AK-03.5).
    @Version
    @Column(name = "version", nullable = false)
    private int version;

    /** Für JPA. */
    protected Aenderungsantrag() {
    }

    /** Legt einen neuen Antrag im Status EINGEREICHT an. */
    public Aenderungsantrag(Land land, int jahr, BigDecimal alterWert, BigDecimal neuerWert,
                            String quelle, String begruendung,
                            Benutzer eingereichtVon, LocalDateTime eingereichtAm) {
        this.land = land;
        this.jahr = jahr;
        this.alterWert = alterWert;
        this.neuerWert = neuerWert;
        this.quelle = quelle;
        this.begruendung = begruendung;
        this.eingereichtVon = eingereichtVon;
        this.eingereichtAm = eingereichtAm;
        setzeStatus(AntragStatus.EINGEREICHT);
    }

    public boolean istOffen() {
        return status == AntragStatus.EINGEREICHT;
    }

    /** Freigabe durch eine Herausgeberin oder einen Herausgeber (I2, I3). */
    public void freigeben(Benutzer herausgeber, LocalDateTime zeitpunkt) {
        pruefeOffen();
        pruefeZeitpunkt(zeitpunkt);
        pruefeVierAugen(herausgeber);
        setzeStatus(AntragStatus.FREIGEGEBEN);
        this.entschiedenVon = herausgeber;
        this.entschiedenAm = zeitpunkt;
    }

    /** Ablehnung mit Pflichtbegründung, nie durch die einreichende Person (I2, I3). */
    public void ablehnen(Benutzer herausgeber, LocalDateTime zeitpunkt, String kommentar) {
        pruefeOffen();
        pruefeZeitpunkt(zeitpunkt);
        pruefeVierAugen(herausgeber);
        if (kommentar == null || kommentar.isBlank()) {
            throw new IllegalStateException("Eine Ablehnung braucht eine Begründung");
        }
        setzeStatus(AntragStatus.ABGELEHNT);
        this.entschiedenVon = herausgeber;
        this.entschiedenAm = zeitpunkt;
        this.entscheidungskommentar = kommentar;
    }

    /** Direkte Übernahme bei abgeschalteter Freigabe, Ausbaustufe 1 (I2). */
    public void automatischUebernehmen(LocalDateTime zeitpunkt) {
        pruefeOffen();
        pruefeZeitpunkt(zeitpunkt);
        setzeStatus(AntragStatus.FREIGEGEBEN);
        this.automatischUebernommen = true;
        this.entschiedenAm = zeitpunkt;
    }

    private void pruefeOffen() {
        if (!istOffen()) {
            throw new IllegalStateException("Antrag " + id + " ist bereits abgeschlossen");
        }
    }

    private void pruefeZeitpunkt(LocalDateTime zeitpunkt) {
        if (zeitpunkt == null) {
            throw new IllegalArgumentException("Zeitpunkt der Entscheidung fehlt");
        }
    }

    // Vergleich über die ID, weil eingereichtVon ein Proxy sein kann.
    private void pruefeVierAugen(Benutzer herausgeber) {
        if (herausgeber == null || herausgeber.getId() == null) {
            throw new IllegalArgumentException("Entscheidende Person fehlt");
        }
        if (herausgeber.getId().equals(eingereichtVon.getId())) {
            throw new IllegalStateException("Über einen eigenen Antrag darf niemand entscheiden");
        }
    }

    private void setzeStatus(AntragStatus neuerStatus) {
        this.status = neuerStatus;
        this.offenKennung = neuerStatus == AntragStatus.EINGEREICHT ? 1 : null;
    }

    public Long getId() {
        return id;
    }

    public Land getLand() {
        return land;
    }

    public int getJahr() {
        return jahr;
    }

    public BigDecimal getAlterWert() {
        return alterWert;
    }

    public BigDecimal getNeuerWert() {
        return neuerWert;
    }

    public String getQuelle() {
        return quelle;
    }

    public String getBegruendung() {
        return begruendung;
    }

    public AntragStatus getStatus() {
        return status;
    }

    public Integer getOffenKennung() {
        return offenKennung;
    }

    public boolean isAutomatischUebernommen() {
        return automatischUebernommen;
    }

    public Benutzer getEingereichtVon() {
        return eingereichtVon;
    }

    public LocalDateTime getEingereichtAm() {
        return eingereichtAm;
    }

    public Benutzer getEntschiedenVon() {
        return entschiedenVon;
    }

    public LocalDateTime getEntschiedenAm() {
        return entschiedenAm;
    }

    public String getEntscheidungskommentar() {
        return entscheidungskommentar;
    }

    public int getVersion() {
        return version;
    }

    @Override
    public String toString() {
        return "Aenderungsantrag[" + id + ", " + status + "]";
    }
}
