package de.likeherotozero.fachlogik;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.context.Initialized;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;

import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Startet beim Deployment den Import in eigener Transaktion.
 */
@ApplicationScoped
public class AnwendungsStart {

    private static final Logger LOG = Logger.getLogger(AnwendungsStart.class.getName());

    @Inject
    ImportService importService;

    public void beimStart(@Observes @Initialized(ApplicationScoped.class) Object ereignis) {
        // Ein Fehler darf das Deployment nicht verhindern. Exception, weil beim
        // Festschreiben auch eine geprüfte RollbackException kommen kann.
        try {
            if (importService.importNoetig()) {
                importService.importieren();
                LOG.info("Import festgeschrieben");
            } else {
                LOG.info("Datenstand vorhanden, kein Import nötig");
            }
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Import fehlgeschlagen, bisheriger Stand bleibt erhalten", e);
        }
    }
}
