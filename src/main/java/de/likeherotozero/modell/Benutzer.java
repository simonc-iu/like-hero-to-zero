package de.likeherotozero.modell;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.io.Serializable;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * Konto einer beitragenden oder herausgebenden Person. Gespeichert werden
 * nur Benutzername, Anzeigename, Passwort-Hash, das Kennzeichen "aktiv"
 * und die Rollen (Datensparsamkeit, N-07). Das Passwort selbst wird nie
 * gespeichert, nur sein gesalzener Hash (N-02).
 */
@Entity
@Table(name = "benutzer",
        uniqueConstraints = @UniqueConstraint(name = "uk_benutzer_benutzername",
                columnNames = "benutzername"))
public class Benutzer implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @NotBlank
    @Size(min = 3, max = 50)
    @Column(name = "benutzername", length = 50, nullable = false)
    private String benutzername;

    @NotBlank
    @Size(max = 100)
    @Column(name = "anzeigename", length = 100, nullable = false)
    private String anzeigename;

    @NotBlank
    @Size(max = 255)
    @Column(name = "passwort_hash", length = 255, nullable = false)
    private String passwortHash;

    // Gesperrte Konten bleiben erhalten, damit die Antragshistorie
    // vollständig bleibt (I6). Sie können sich nur nicht mehr anmelden.
    @Column(name = "aktiv", nullable = false)
    private boolean aktiv = true;

    // Mindestens eine Rolle (1..*). Die Rollen werden sofort mitgeladen,
    // weil ein Konto höchstens zwei Rollen hat und die Kontenanlage sie
    // direkt prüft. Die Oberfläche fragt Rollen nicht hier ab, sondern über
    // den SecurityContext.
    @NotEmpty
    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(name = "benutzer_rolle",
            joinColumns = @JoinColumn(name = "benutzer_id"),
            inverseJoinColumns = @JoinColumn(name = "rolle_name"))
    private Set<Rolle> rollen = new HashSet<>();

    /** Für JPA. */
    protected Benutzer() {
    }

    public Benutzer(String benutzername, String anzeigename, String passwortHash) {
        this.benutzername = benutzername;
        this.anzeigename = anzeigename;
        this.passwortHash = passwortHash;
    }

    public Long getId() {
        return id;
    }

    public String getBenutzername() {
        return benutzername;
    }

    public String getAnzeigename() {
        return anzeigename;
    }

    public void setAnzeigename(String anzeigename) {
        this.anzeigename = anzeigename;
    }

    public String getPasswortHash() {
        return passwortHash;
    }

    public void setPasswortHash(String passwortHash) {
        this.passwortHash = passwortHash;
    }

    public boolean isAktiv() {
        return aktiv;
    }

    public void setAktiv(boolean aktiv) {
        this.aktiv = aktiv;
    }

    /** Nur lesend, Rollen kommen über rolleHinzufuegen dazu. */
    public Set<Rolle> getRollen() {
        return Collections.unmodifiableSet(rollen);
    }

    public void rolleHinzufuegen(Rolle rolle) {
        rollen.add(rolle);
    }

    // Kein toString mit dem Hash, damit er nicht in Protokolle gelangt.
    @Override
    public String toString() {
        return "Benutzer[" + id + ", " + benutzername + "]";
    }
}
