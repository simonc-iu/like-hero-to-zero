package de.likeherotozero.persistenz;

import de.likeherotozero.modell.Aenderungsantrag;
import de.likeherotozero.modell.AntragStatus;
import de.likeherotozero.modell.Benutzer;
import de.likeherotozero.modell.Land;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import java.util.List;
import java.util.Optional;

/**
 * Datenzugriff für Änderungsanträge.
 *
 * Seiten zeigen Anträge erst nach dem Ende der Transaktion an. Land und
 * beteiligte Personen sind in der Entität LAZY, deshalb lädt jede Abfrage
 * für Seiten sie mit JOIN FETCH gleich mit. Sonst käme es beim Anzeigen zu
 * einer LazyInitializationException.
 */
@ApplicationScoped
public class AntragDao {

    // Gemeinsamer Anfang aller Abfragen für Seiten. Entschieden hat nur bei
    // abgeschlossenen Anträgen jemand, und auch dort nicht bei automatischer
    // Übernahme. Deshalb dort LEFT JOIN.
    private static final String MIT_BEZIEHUNGEN =
            "SELECT a FROM Aenderungsantrag a "
            + "JOIN FETCH a.land "
            + "JOIN FETCH a.eingereichtVon "
            + "LEFT JOIN FETCH a.entschiedenVon ";

    @PersistenceContext
    private EntityManager em;

    public Optional<Aenderungsantrag> finde(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        return em.createQuery(MIT_BEZIEHUNGEN + "WHERE a.id = :id",
                        Aenderungsantrag.class)
                .setParameter("id", id)
                .getResultList().stream()
                .findFirst();
    }

    /**
     * Anträge einer Person, neueste zuerst. Ohne Status alle ihre Anträge.
     * Zwei feste Abfragen statt „:status IS NULL OR …“, weil ein leerer
     * Parameter je nach Datenbank anders behandelt wird.
     */
    public List<Aenderungsantrag> vonBenutzer(Benutzer benutzer, AntragStatus status) {
        if (status == null) {
            return em.createQuery(MIT_BEZIEHUNGEN
                            + "WHERE a.eingereichtVon = :benutzer "
                            + "ORDER BY a.eingereichtAm DESC", Aenderungsantrag.class)
                    .setParameter("benutzer", benutzer)
                    .getResultList();
        }
        return em.createQuery(MIT_BEZIEHUNGEN
                        + "WHERE a.eingereichtVon = :benutzer AND a.status = :status "
                        + "ORDER BY a.eingereichtAm DESC", Aenderungsantrag.class)
                .setParameter("benutzer", benutzer)
                .setParameter("status", status)
                .getResultList();
    }

    /** Der höchstens eine offene Antrag für Land und Jahr (I7). */
    public Optional<Aenderungsantrag> offenerAntrag(Land land, int jahr) {
        return em.createQuery(
                        "SELECT a FROM Aenderungsantrag a "
                        + "WHERE a.land = :land AND a.jahr = :jahr "
                        + "AND a.status = :status", Aenderungsantrag.class)
                .setParameter("land", land)
                .setParameter("jahr", jahr)
                .setParameter("status", AntragStatus.EINGEREICHT)
                .getResultList().stream()
                .findFirst();
    }

    /**
     * flush(), damit Sperr- und Eindeutigkeitsfehler noch im Dienst auftreten
     * und nicht erst beim Commit.
     */
    public void schreiben() {
        em.flush();
    }

    public Aenderungsantrag speichern(Aenderungsantrag antrag) {
        if (antrag.getId() == null) {
            em.persist(antrag);
            return antrag;
        }
        return em.merge(antrag);
    }
}
