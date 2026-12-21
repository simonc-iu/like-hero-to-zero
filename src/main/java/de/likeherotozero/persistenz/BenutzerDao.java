package de.likeherotozero.persistenz;

import de.likeherotozero.modell.Benutzer;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import java.util.Optional;

/**
 * Datenzugriff für Benutzerkonten. Gebraucht für die Anmeldung und in
 * der Fachlogik (wer hat eingereicht, wer entscheidet).
 */
@ApplicationScoped
public class BenutzerDao {

    @PersistenceContext
    private EntityManager em;

    /** Rollen sind EAGER und kommen deshalb mit. */
    public Optional<Benutzer> finde(String benutzername) {
        if (benutzername == null) {
            return Optional.empty();
        }
        return em.createQuery(
                        "SELECT b FROM Benutzer b WHERE b.benutzername = :name",
                        Benutzer.class)
                .setParameter("name", benutzername)
                .getResultList().stream()
                .findFirst();
    }

    public Benutzer speichern(Benutzer benutzer) {
        if (benutzer.getId() == null) {
            em.persist(benutzer);
            return benutzer;
        }
        return em.merge(benutzer);
    }
}
