package de.likeherotozero.persistenz;

import de.likeherotozero.modell.Emissionswert;
import de.likeherotozero.modell.Land;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import java.util.List;
import java.util.Optional;

/**
 * Datenzugriff für Jahreswerte. Ein Wert ist über Land und Jahr
 * eindeutig (uk_emissionswert_land_jahr).
 */
@ApplicationScoped
public class EmissionswertDao {

    @PersistenceContext
    private EntityManager em;

    public Optional<Emissionswert> finde(Land land, int jahr) {
        return em.createQuery(
                "SELECT e FROM Emissionswert e "
                + "WHERE e.land = :land AND e.jahr = :jahr", Emissionswert.class)
                .setParameter("land", land)
                .setParameter("jahr", jahr)
                .getResultList().stream()
                .findFirst();
    }

    /**
     * Wert mit dem höchsten Jahr, also der aktuellste vorhandene Wert. Der
     * Antrag kommt mit, weil die Seite die Herkunft eines Beitrags anzeigt
     * und die Entität nach der Abfrage losgelöst ist.
     */
    public Optional<Emissionswert> juengster(Land land) {
        return em.createQuery(
                "SELECT e FROM Emissionswert e LEFT JOIN FETCH e.antrag "
                + "WHERE e.land = :land ORDER BY e.jahr DESC", Emissionswert.class)
                .setParameter("land", land)
                .setMaxResults(1)
                .getResultList().stream()
                .findFirst();
    }

    /**
     * Die letzten {@code anzahl} vorhandenen Jahreswerte, das jüngste zuerst,
     * so wie die Tabelle in S1 sie zeigt (AK-01.7). Fehlt ein Jahr, zählt das
     * nächste vorhandene. Den Antrag lädt die Abfrage wie bei
     * {@link #juengster(Land)} mit.
     */
    public List<Emissionswert> verlauf(Land land, int anzahl) {
        return em.createQuery(
                "SELECT e FROM Emissionswert e LEFT JOIN FETCH e.antrag "
                + "WHERE e.land = :land ORDER BY e.jahr DESC", Emissionswert.class)
                .setParameter("land", land)
                .setMaxResults(anzahl)
                .getResultList();
    }

    /** Alle Jahreswerte eines Landes, für den Abgleich beim Import. */
    public List<Emissionswert> alleVon(Land land) {
        return em.createQuery(
                "SELECT e FROM Emissionswert e WHERE e.land = :land", Emissionswert.class)
                .setParameter("land", land)
                .getResultList();
    }

    /**
     * Schreibt und leert den Persistenzkontext, damit der Import nicht tausende
     * Objekte im Speicher hält. Danach sind geladene Objekte losgelöst.
     */
    public void schreibenUndLeeren() {
        em.flush();
        em.clear();
    }

    /** Neue Werte werden angelegt, losgelöste zusammengeführt. Verwaltete brauchen keinen Aufruf. */
    public Emissionswert speichern(Emissionswert wert) {
        if (wert.getId() == null) {
            em.persist(wert);
            return wert;
        }
        return em.merge(wert);
    }
}
