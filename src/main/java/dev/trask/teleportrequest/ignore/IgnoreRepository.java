package dev.trask.teleportrequest.ignore;

import java.util.Set;
import java.util.UUID;

/**
 * Speichert, welche Spieler keine Teleportanfragen erhalten möchten.
 *
 * <p>Die Einstellung muss einen Serverneustart überdauern, siehe
 * {@link YamlIgnoreRepository}.</p>
 */
public interface IgnoreRepository {

    /**
     * @return {@code true}, wenn der Spieler aktuell keine Anfragen empfangen möchte
     */
    boolean isIgnoring(UUID player);

    /**
     * Schaltet den Ignorieren-Status um.
     *
     * @return der neue Status
     */
    boolean toggle(UUID player);

    /**
     * Setzt den Ignorieren-Status explizit.
     */
    void set(UUID player, boolean ignoring);

    /**
     * @return alle Spieler, die aktuell Anfragen blockieren
     */
    Set<UUID> ignoring();

    /**
     * Schreibt den Zustand persistent weg.
     */
    void save();
}
