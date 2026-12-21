package de.likeherotozero.persistenz;

import de.likeherotozero.modell.Datenstand;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import java.util.Optional;

/**
 * Datenzugriff für Importstände. Jeder Import legt einen neuen
 * Datenstand an, angezeigt wird immer der jüngste.
 */
@ApplicationScoped
public class DatenstandDao {

    @PersistenceContext
    private EntityManager em;

    /** Jüngster Import. Bei gleichem Zeitpunkt entscheidet die höhere Id. */
    public Optional<Datenstand> aktueller() {
        return em.createQuery(
                        "SELECT d FROM Datenstand d "
                        + "ORDER BY d.importiertAm DESC, d.id DESC", Datenstand.class)
                .setMaxResults(1)
                .getResultList().stream()
                .findFirst();
    }

    public Datenstand speichern(Datenstand stand) {
        if (stand.getId() == null) {
            em.persist(stand);
            return stand;
        }
        return em.merge(stand);
    }
}
