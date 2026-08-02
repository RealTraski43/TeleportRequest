package dev.trask.teleportrequest.request;

/**
 * Ergebnis des Versuchs, eine neue Teleportanfrage zu erstellen.
 */
public enum RequestResult {

    /** Anfrage wurde angelegt. */
    CREATED,

    /** Ein Spieler kann sich nicht selbst anfragen. */
    SELF_REQUEST,

    /** Es existiert bereits eine offene Anfrage desselben Spielers an dasselbe Ziel. */
    ALREADY_PENDING
}
