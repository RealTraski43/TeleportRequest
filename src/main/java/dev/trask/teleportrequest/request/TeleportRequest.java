package dev.trask.teleportrequest.request;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Eine einzelne, zeitlich begrenzte Teleportanfrage von {@code sender} an {@code target}.
 *
 * <p>Die Klasse ist bewusst frei von Bukkit-Typen, damit die Fachlogik ohne laufenden
 * Server getestet werden kann.</p>
 *
 * @param sender    Spieler, der sich teleportieren möchte
 * @param target    Spieler, zu dem teleportiert werden soll
 * @param createdAt Zeitpunkt der Erstellung
 * @param expiresAt Zeitpunkt, ab dem die Anfrage verfällt
 */
public record TeleportRequest(UUID sender, UUID target, Instant createdAt, Instant expiresAt) {

    public TeleportRequest {
        Objects.requireNonNull(sender, "sender");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(expiresAt, "expiresAt");
    }

    /**
     * @param now aktueller Zeitpunkt
     * @return {@code true}, wenn die Anfrage zum übergebenen Zeitpunkt abgelaufen ist
     */
    public boolean isExpired(Instant now) {
        return !now.isBefore(this.expiresAt);
    }

    /**
     * @param now aktueller Zeitpunkt
     * @return verbleibende Sekunden bis zum Ablauf (nie negativ)
     */
    public long remainingSeconds(Instant now) {
        final long seconds = (this.expiresAt.toEpochMilli() - now.toEpochMilli() + 999L) / 1000L;
        return Math.max(0L, seconds);
    }
}
