package de.likeherotozero.modell;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.util.Objects;

/**
 * Feste Rolle eines Kontos. Rollen stehen als Daten in einer eigenen
 * Tabelle, weil ein Konto beide Rollen haben kann. Die beiden Werte legt
 * schema.sql an.
 */
@Entity
@Table(name = "rolle")
public class Rolle implements Serializable {

    private static final long serialVersionUID = 1L;

    // Geschlechtsneutrale Bezeichnungen nach der Tätigkeit (E9).
    public static final String WISSENSCHAFT = "WISSENSCHAFT";
    public static final String HERAUSGABE = "HERAUSGABE";

    @Id
    @Column(name = "name", length = 20)
    private String name;

    /** Für JPA. */
    protected Rolle() {
    }

    public Rolle(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        // Über den Getter, weil o ein Proxy von Hibernate sein kann, dessen
        // Felder erst beim Methodenaufruf geladen werden.
        if (!(o instanceof Rolle other)) {
            return false;
        }
        return name != null && name.equals(other.getName());
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(name);
    }

    @Override
    public String toString() {
        return "Rolle[" + name + "]";
    }
}
