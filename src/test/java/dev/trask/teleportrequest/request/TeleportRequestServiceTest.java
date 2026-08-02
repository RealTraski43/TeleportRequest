package dev.trask.teleportrequest.request;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Fachliche Tests der Anfrageverwaltung – bewusst ohne laufenden Server.
 */
class TeleportRequestServiceTest {

    private static final Duration TIMEOUT = Duration.ofSeconds(60);

    private final UUID alice = UUID.randomUUID();
    private final UUID bob = UUID.randomUUID();
    private final UUID chris = UUID.randomUUID();

    private MutableClock clock;
    private TeleportRequestService service;

    @BeforeEach
    void setUp() {
        this.clock = new MutableClock(Instant.parse("2026-08-02T20:00:00Z"));
        this.service = new TeleportRequestService(this.clock, TIMEOUT);
    }

    @Test
    @DisplayName("Eine Anfrage kann innerhalb des Zeitfensters angenommen werden")
    void acceptWithinTimeout() {
        assertEquals(RequestResult.CREATED, this.service.create(this.alice, this.bob));

        this.clock.advance(Duration.ofSeconds(59));

        final Optional<TeleportRequest> accepted = this.service.consume(this.bob, this.alice);
        assertTrue(accepted.isPresent());
        assertEquals(this.alice, accepted.orElseThrow().sender());
        assertTrue(this.service.pendingFor(this.bob).isEmpty(), "Anfrage muss nach dem Annehmen entfernt sein");
    }

    @Test
    @DisplayName("Nach 60 Sekunden ist eine Anfrage nicht mehr gueltig")
    void requestExpiresAfterTimeout() {
        this.service.create(this.alice, this.bob);

        this.clock.advance(Duration.ofSeconds(60));

        assertTrue(this.service.consume(this.bob, this.alice).isEmpty());
        assertTrue(this.service.pendingFor(this.bob).isEmpty());
    }

    @Test
    @DisplayName("Abgelaufene Anfragen werden beim Aufraeumen gemeldet")
    void expiredRequestsAreReported() {
        this.service.create(this.alice, this.bob);
        this.service.create(this.chris, this.bob);

        assertTrue(this.service.removeExpired().isEmpty());

        this.clock.advance(Duration.ofSeconds(61));

        final List<TeleportRequest> expired = this.service.removeExpired();
        assertEquals(2, expired.size());
        assertTrue(this.service.removeExpired().isEmpty(), "Abgelaufene Anfragen duerfen nur einmal gemeldet werden");
    }

    @Test
    @DisplayName("Ein Spieler kann sich nicht selbst anfragen")
    void selfRequestIsRejected() {
        assertEquals(RequestResult.SELF_REQUEST, this.service.create(this.alice, this.alice));
        assertTrue(this.service.pendingFor(this.alice).isEmpty());
    }

    @Test
    @DisplayName("Doppelte Anfragen an dasselbe Ziel werden abgewiesen")
    void duplicateRequestIsRejected() {
        assertEquals(RequestResult.CREATED, this.service.create(this.alice, this.bob));
        assertEquals(RequestResult.ALREADY_PENDING, this.service.create(this.alice, this.bob));

        this.clock.advance(Duration.ofSeconds(61));

        assertEquals(RequestResult.CREATED, this.service.create(this.alice, this.bob),
                "Nach Ablauf muss erneut angefragt werden koennen");
    }

    @Test
    @DisplayName("Mehrere Anfragen werden getrennt verwaltet, die juengste zuerst beantwortet")
    void multipleRequestsAreTrackedIndividually() {
        this.service.create(this.alice, this.bob);
        this.clock.advance(Duration.ofSeconds(1));
        this.service.create(this.chris, this.bob);

        assertEquals(2, this.service.pendingFor(this.bob).size());

        final Optional<TeleportRequest> latest = this.service.consumeLatest(this.bob);
        assertTrue(latest.isPresent());
        assertEquals(this.chris, latest.orElseThrow().sender());
        assertEquals(1, this.service.pendingFor(this.bob).size());
    }

    @Test
    @DisplayName("Beim Verlassen des Servers werden alle Anfragen des Spielers entfernt")
    void requestsAreRemovedWhenPlayerLeaves() {
        this.service.create(this.alice, this.bob);
        this.service.create(this.bob, this.chris);

        final List<TeleportRequest> removed = this.service.removeAllInvolving(this.bob);

        assertEquals(2, removed.size());
        assertTrue(this.service.pendingFor(this.bob).isEmpty());
        assertTrue(this.service.pendingFor(this.chris).isEmpty());
    }

    @Test
    @DisplayName("Die verbleibende Zeit wird korrekt berechnet")
    void remainingSecondsAreReported() {
        this.service.create(this.alice, this.bob);
        this.clock.advance(Duration.ofSeconds(20));

        final TeleportRequest request = this.service.latest(this.bob).orElseThrow();
        assertEquals(40L, request.remainingSeconds(this.clock.instant()));
        assertFalse(request.isExpired(this.clock.instant()));
    }

    /**
     * Steuerbare Uhr, damit Ablaufzeiten ohne echtes Warten getestet werden koennen.
     */
    private static final class MutableClock extends Clock {

        private Instant now;

        private MutableClock(final Instant now) {
            this.now = now;
        }

        void advance(final Duration duration) {
            this.now = this.now.plus(duration);
        }

        @Override
        public ZoneOffset getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(final java.time.ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return this.now;
        }
    }
}
