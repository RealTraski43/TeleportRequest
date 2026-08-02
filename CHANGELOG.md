# Changelog

Alle nennenswerten Änderungen an diesem Projekt werden hier dokumentiert.
Das Format orientiert sich an [Keep a Changelog](https://keepachangelog.com/de/1.1.0/),
die Versionierung an [Semantic Versioning](https://semver.org/lang/de/).

## [1.0.0] – 2026-08-02

### Hinzugefügt

* Teleportanfrage-Mechanik zwischen zwei Spielern mit 60 Sekunden Zeitfenster
* `/tpa <spieler>` – Anfrage an einen online befindlichen Spieler senden
* `/tpaccept [spieler]` – Anfrage annehmen, der Anfragende wird teleportiert
* `/tpdeny [spieler]` – Anfrage ablehnen
* `/tpignore [an|aus]` – eingehende Anfragen blockieren bzw. erlauben, persistent gespeichert
* `/teleportrequest reload|version` – Konfiguration und Sprachdateien neu laden
* Mehrsprachigkeit: Deutsch (Standard) und US-Englisch, Auswahl anhand der Client-Sprache
* Anklickbare `[Annehmen]` / `[Ablehnen]`-Buttons in der Benachrichtigung
* Tab-Vervollständigung: offene Anfragen bei `/tpaccept` und `/tpdeny`
* Automatisches Aufräumen abgelaufener Anfragen sowie beim Verlassen des Servers
* Unit-Tests der Anfragelogik (JUnit 5) und GitHub-Actions-Build
