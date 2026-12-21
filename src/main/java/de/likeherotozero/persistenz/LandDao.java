package de.likeherotozero.persistenz;

import de.likeherotozero.modell.Gebietstyp;
import de.likeherotozero.modell.Land;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import java.util.List;
import java.util.Optional;

/**
 * Datenzugriff für Länder und Aggregate. Schlüssel ist der ISO3-Code
 * der Weltbank, er wird nicht von der Datenbank vergeben.
 */
@ApplicationScoped
public class LandDao {

    @PersistenceContext
    private EntityManager em;

    public Optional<Land> finde(String iso3) {
        if (iso3 == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(em.find(Land.class, iso3));
    }

    /**
     * Alle Einträge, Länder und Aggregate, nach ISO3-Code. Nach deutschen
     * Regeln sortiert erst der Dienst über den Anzeigenamen (E17), weil die
     * Datenbank den Rückfall auf den englischen Namen nicht kennt.
     */
    public List<Land> alleLaender() {
        return em.createQuery(
                "SELECT l FROM Land l ORDER BY l.iso3", Land.class)
                .getResultList();
    }

    /**
     * Länder (keine Aggregate), für die der Datensatz keinen einzigen Wert
     * enthält. Für den Hinweis auf „Über die Daten“ (AK-01.3).
     */
    public List<Land> ohneWerte() {
        return em.createQuery(
                "SELECT l FROM Land l WHERE l.gebietstyp = :typ "
                + "AND NOT EXISTS (SELECT e FROM Emissionswert e WHERE e.land = l) "
                + "ORDER BY l.iso3", Land.class)
                .setParameter("typ", Gebietstyp.LAND)
                .getResultList();
    }

    /**
     * Den ISO3-Code vergibt die Quelle, deshalb entscheidet find() zwischen
     * persist und merge.
     */
    public Land speichern(Land land) {
        if (em.contains(land)) {
            return land;
        }
        if (em.find(Land.class, land.getIso3()) == null) {
            em.persist(land);
            return land;
        }
        return em.merge(land);
    }
}
