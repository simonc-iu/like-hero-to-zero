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
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

/**
 * Veröffentlichter CO2-Wert eines Landes in einem Jahr, Einheit Mt CO2e.
 * Fachlich eindeutig ist die Kombination aus Land und Jahr. Der Wert
 * stammt entweder aus dem Import (mit Datenstand) oder aus einem
 * Änderungsantrag (mit Antrag), nie aus beidem (I1).
 */
@Entity
@Table(name = "emissionswert",
        uniqueConstraints = @UniqueConstraint(name = "uk_emissionswert_land_jahr",
                columnNames = {"land_iso3", "jahr"}))
public class Emissionswert implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "land_iso3", nullable = false)
    private Land land;

    @Min(1970)
    @Column(name = "jahr", nullable = false)
    private int jahr;

    @NotNull
    @DecimalMin("0")
    @Digits(integer = 8, fraction = 4)
    @Column(name = "wert_mt", precision = 12, scale = 4, nullable = false)
    private BigDecimal wertMt;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "herkunft", length = 10, nullable = false)
    private Herkunft herkunft;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "datenstand_id")
    private Datenstand datenstand;

    /** Antrag, aus dem der Wert zuletzt stammt (0..1 zu 0..1). */
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "antrag_id", unique = true)
    private Aenderungsantrag antrag;

    @NotNull
    @Column(name = "geaendert_am", nullable = false)
    private LocalDateTime geaendertAm;

    // Optimistische Sperre gegen verlorene Änderungen (E16).
    @Version
    @Column(name = "version", nullable = false)
    private int version;

    /** Für JPA. */
    protected Emissionswert() {
    }

    public Emissionswert(Land land, int jahr) {
        this.land = land;
        this.jahr = jahr;
    }

    /**
     * Wert aus dem Import übernehmen. Ein vorheriger Antragsbezug entfällt.
     * Ist der Wert schon unverändert aus einem Import vorhanden, bleibt alles
     * wie es ist. So steigen Version und Änderungszeitpunkt bei einem
     * erneuten Import nur für Werte, die sich wirklich geändert haben.
     * Ob ein Beitrag überschrieben werden darf, entscheidet der Dienst (F6).
     *
     * @return true, wenn sich etwas geändert hat. Der Import zählt damit,
     *         so steht die Regel „unverändert“ nur an dieser einen Stelle.
     */
    public boolean uebernehmeAusImport(BigDecimal wert, Datenstand stand) {
        if (herkunft == Herkunft.IMPORT && wertMt != null && wertMt.compareTo(wert) == 0) {
            return false;
        }
        this.wertMt = wert;
        this.herkunft = Herkunft.IMPORT;
        this.datenstand = stand;
        this.antrag = null;
        return true;
    }

    /**
     * Wert aus einem freigegebenen Antrag übernehmen. Der Antrag muss
     * freigegeben sein und dasselbe Land und Jahr betreffen (I1).
     */
    public void uebernehmeAusAntrag(Aenderungsantrag freigegebenerAntrag) {
        if (freigegebenerAntrag.getStatus() != AntragStatus.FREIGEGEBEN) {
            throw new IllegalStateException("Nur freigegebene Anträge werden übernommen");
        }
        if (freigegebenerAntrag.getJahr() != jahr
                || !freigegebenerAntrag.getLand().getIso3().equals(land.getIso3())) {
            throw new IllegalStateException("Antrag betrifft ein anderes Land oder Jahr");
        }
        this.wertMt = freigegebenerAntrag.getNeuerWert();
        this.herkunft = Herkunft.BEITRAG;
        this.antrag = freigegebenerAntrag;
        this.datenstand = null;
    }

    // Zeitpunkt der letzten Änderung setzt die Entität selbst, damit kein
    // Speichervorgang ihn vergessen kann. Auf Sekunden gekürzt, weil die
    // Spalte DATETIME nur ganze Sekunden speichert. So stimmen der Wert im
    // Speicher und der gespeicherte Wert überein.
    @PrePersist
    @PreUpdate
    void aktualisiereZeitpunkt() {
        geaendertAm = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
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

    public BigDecimal getWertMt() {
        return wertMt;
    }

    public Herkunft getHerkunft() {
        return herkunft;
    }

    public Datenstand getDatenstand() {
        return datenstand;
    }

    public Aenderungsantrag getAntrag() {
        return antrag;
    }

    public LocalDateTime getGeaendertAm() {
        return geaendertAm;
    }

    public int getVersion() {
        return version;
    }

    @Override
    public String toString() {
        return "Emissionswert[" + id + ", " + jahr + ", " + wertMt + "]";
    }
}
