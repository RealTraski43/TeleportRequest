package dev.trask.teleportrequest.request;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Verwaltet alle offenen Teleportanfragen.
 *
 * <p>Die Anfragen werden nach Zielspieler gruppiert, sodass ein Spieler mehrere eingehende
 * Anfragen gleichzeitig haben kann und diese gezielt per Spielername annehmen oder ablehnen
 * kann. Bewusst ohne Bukkit-Abhängigkeiten, damit die Logik unit-testbar bleibt.</p>
 */
public final class TeleportRequestService {

    /** Ziel-UUID -&gt; (Absender-UUID -&gt; Anfrage). */
    private final Map<UUID, Map<UUID, TeleportRequest>> incoming = new ConcurrentHashMap<>();

    private final Clock clock;

    private volatile Duration timeout;

    public TeleportRequestService(final Clock clock, final Duration timeout) {
        this.clock = clock;
        this.timeout = timeout;
    }

    /**
     * Legt eine neue Anfrage an.
     *
     * @param sender anfragender Spieler
     * @param target Zielspieler
     * @return Ergebnis des Versuchs
     */
    public RequestResult create(final UUID sender, final UUID target) {
        if (sender.equals(target)) {
            return RequestResult.SELF_REQUEST;
        }

        final Instant now = this.clock.instant();
        final Map<UUID, TeleportRequest> requests =
                this.incoming.computeIfAbsent(target, key -> new ConcurrentHashMap<>());

        final TeleportRequest existing = requests.get(sender);
        if (existing != null && !existing.isExpired(now)) {
            return RequestResult.ALREADY_PENDING;
        }

        requests.put(sender, new TeleportRequest(sender, target, now, now.plus(this.timeout)));
        return RequestResult.CREATED;
    }

    /**
     * Entnimmt die Anfrage eines bestimmten Absenders an das Ziel.
     *
     * @return die Anfrage, falls sie existiert und noch gültig ist
     */
    public Optional<TeleportRequest> consume(final UUID target, final UUID sender) {
        final Map<UUID, TeleportRequest> requests = this.incoming.get(target);
        if (requests == null) {
            return Optional.empty();
        }

        final TeleportRequest request = requests.remove(sender);
        cleanUpEmpty(target);

        if (request == null || request.isExpired(this.clock.instant())) {
            return Optional.empty();
        }
        return Optional.of(request);
    }

    /**
     * Entnimmt die zuletzt eingegangene, noch gültige Anfrage an das Ziel. Wird genutzt, wenn
     * {@code /tpaccept} oder {@code /tpdeny} ohne Spielernamen ausgeführt wird.
     */
    public Optional<TeleportRequest> consumeLatest(final UUID target) {
        return latest(target).flatMap(request -> consume(target, request.sender()));
    }

    /**
     * @return die zuletzt eingegangene, noch gültige Anfrage an das Ziel (ohne sie zu entfernen)
     */
    public Optional<TeleportRequest> latest(final UUID target) {
        final Instant now = this.clock.instant();
        final Map<UUID, TeleportRequest> requests = this.incoming.get(target);
        if (requests == null) {
            return Optional.empty();
        }
        return requests.values().stream()
                .filter(request -> !request.isExpired(now))
                .max(Comparator.comparing(TeleportRequest::createdAt));
    }

    /**
     * @return alle offenen, noch gültigen Anfragen an das Ziel
     */
    public List<TeleportRequest> pendingFor(final UUID target) {
        final Instant now = this.clock.instant();
        final Map<UUID, TeleportRequest> requests = this.incoming.get(target);
        if (requests == null) {
            return List.of();
        }
        return requests.values().stream()
                .filter(request -> !request.isExpired(now))
                .sorted(Comparator.comparing(TeleportRequest::createdAt))
                .toList();
    }

    /**
     * Entfernt alle abgelaufenen Anfragen.
     *
     * @return die entfernten Anfragen, damit beide Beteiligten informiert werden können
     */
    public List<TeleportRequest> removeExpired() {
        final Instant now = this.clock.instant();
        final List<TeleportRequest> expired = new ArrayList<>();

        this.incoming.forEach((target, requests) -> {
            requests.values().removeIf(request -> {
                if (request.isExpired(now)) {
                    expired.add(request);
                    return true;
                }
                return false;
            });
            cleanUpEmpty(target);
        });

        return List.copyOf(expired);
    }

    /**
     * Entfernt alle Anfragen, an denen der Spieler beteiligt ist – etwa beim Verlassen des Servers.
     *
     * @return die entfernten Anfragen
     */
    public List<TeleportRequest> removeAllInvolving(final UUID player) {
        final List<TeleportRequest> removed = new ArrayList<>();

        final Map<UUID, TeleportRequest> ownRequests = this.incoming.remove(player);
        if (ownRequests != null) {
            removed.addAll(ownRequests.values());
        }

        this.incoming.forEach((target, requests) -> {
            final TeleportRequest request = requests.remove(player);
            if (request != null) {
                removed.add(request);
            }
            cleanUpEmpty(target);
        });

        return List.copyOf(removed);
    }

    /**
     * Setzt die Gültigkeitsdauer neuer Anfragen (wird beim Reload der Konfiguration genutzt).
     */
    public void timeout(final Duration timeout) {
        this.timeout = timeout;
    }

    public Duration timeout() {
        return this.timeout;
    }

    private void cleanUpEmpty(final UUID target) {
        this.incoming.computeIfPresent(target, (key, requests) -> requests.isEmpty() ? null : requests);
    }
}
