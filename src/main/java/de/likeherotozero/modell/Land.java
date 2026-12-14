package de.likeherotozero.modell;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.io.Serializable;
import java.util.Objects;

/**
 * Ökonomie oder Aggregat laut Weltbank. Schlüssel ist der ISO3-Code,
 * den die Quelle vergibt. Er erscheint auch in der Adresse der
 * Länderansicht (?land=DEU).
 */
@Entity
@Table(name = "land")
public class Land implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @NotNull
    @Pattern(regexp = "[A-Z]{3}")
    @Column(name = "iso3", length = 3)
    private String iso3;

    // Die Weltbank nutzt für Aggregate auch Ziffern, etwa "1W" für die Welt.
    @Pattern(regexp = "[A-Z0-9]{2}")
    @Column(name = "iso2", length = 2)
    private String iso2;

    @Size(max = 100)
    @Column(name = "name_de", length = 100)
    private String nameDe;

    @NotBlank
    @Size(max = 100)
    @Column(name = "name_en", length = 100, nullable = false)
    private String nameEn;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "gebietstyp", length = 10, nullable = false)
    private Gebietstyp gebietstyp;

    @Size(max = 60)
    @Column(name = "region", length = 60)
    private String region;

    @Size(max = 60)
    @Column(name = "einkommensgruppe", length = 60)
    private String einkommensgruppe;

    /** Für JPA. */
    protected Land() {
    }

    public Land(String iso3, String nameEn, Gebietstyp gebietstyp) {
        this.iso3 = iso3;
        this.nameEn = nameEn;
        this.gebietstyp = gebietstyp;
    }

    /** Deutscher Name, sonst der englische Name laut Quelle. */
    public String getAnzeigename() {
        return nameDe != null ? nameDe : nameEn;
    }

    public boolean istWaehlbarFuerAntrag() {
        return gebietstyp == Gebietstyp.LAND;
    }

    public String getIso3() {
        return iso3;
    }

    public String getIso2() {
        return iso2;
    }

    public void setIso2(String iso2) {
        this.iso2 = iso2;
    }

    public String getNameDe() {
        return nameDe;
    }

    public void setNameDe(String nameDe) {
        this.nameDe = nameDe;
    }

    public String getNameEn() {
        return nameEn;
    }

    public void setNameEn(String nameEn) {
        this.nameEn = nameEn;
    }

    public Gebietstyp getGebietstyp() {
        return gebietstyp;
    }

    public void setGebietstyp(Gebietstyp gebietstyp) {
        this.gebietstyp = gebietstyp;
    }

    public String getRegion() {
        return region;
    }

    public void setRegion(String region) {
        this.region = region;
    }

    public String getEinkommensgruppe() {
        return einkommensgruppe;
    }

    public void setEinkommensgruppe(String einkommensgruppe) {
        this.einkommensgruppe = einkommensgruppe;
    }

    // Gleichheit über den fachlichen Schlüssel. Das braucht später der
    // Konverter der Länderauswahl, der Objekte über den ISO3-Code vergleicht.
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        // Über den Getter, weil o ein Proxy von Hibernate sein kann, dessen
        // Felder erst beim Methodenaufruf geladen werden.
        if (!(o instanceof Land other)) {
            return false;
        }
        return iso3 != null && iso3.equals(other.getIso3());
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(iso3);
    }

    @Override
    public String toString() {
        return "Land[" + iso3 + "]";
    }
}
