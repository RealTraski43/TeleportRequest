# TeleportRequest

Minecraft-Plugin für **Paper 26.2**, das eine Teleportanfrage-Mechanik zwischen zwei Spielern
bereitstellt – mehrsprachig (Deutsch als Standard, US-Englisch) und mit persistenter
Ignorieren-Funktion.

> Testprojekt zur Bewertung. Umgesetzt mit Gradle (Kotlin DSL) und Java 25 gegen die Paper-API.

---

## Funktionsumfang

| Befehl | Aliase | Beschreibung |
| --- | --- | --- |
| `/tpa <spieler>` | `/tpask` | Sendet eine Teleportanfrage an einen online befindlichen Spieler. |
| `/tpaccept [spieler]` | `/tpyes` | Nimmt eine Anfrage an (innerhalb von 60 Sekunden). Der Anfragende wird teleportiert. |
| `/tpdeny [spieler]` | `/tpno` | Lehnt eine Anfrage ab (innerhalb von 60 Sekunden). |
| `/tpignore [an\|aus]` | – | Blockiert bzw. erlaubt eingehende Anfragen. Ohne Argument wird umgeschaltet. |
| `/teleportrequest reload\|version` | `/tprequest` | Lädt Konfiguration und Sprachdateien neu. |

Details:

* **Zeitfenster:** Anfragen verfallen nach 60 Sekunden (konfigurierbar). Beide Beteiligten werden
  beim Verfall informiert.
* **Mehrere Anfragen:** Ein Spieler kann Anfragen von mehreren Spielern gleichzeitig erhalten und
  gezielt beantworten (`/tpaccept <spieler>`). Ohne Argument wird die jüngste Anfrage verwendet.
* **Tab-Vervollständigung:** `/tpa` schlägt sichtbare Online-Spieler vor, `/tpaccept` und `/tpdeny`
  ausschließlich Spieler mit tatsächlich offener Anfrage.
* **Anklickbare Buttons:** Die Benachrichtigung enthält `[Annehmen]` / `[Ablehnen]` als Klick-Aktion.
* **`/tpignore` ist persistent:** Der Status wird in `ignored-players.yml` gespeichert und überdauert
  einen Serverneustart. Beim Aktivieren werden offene Anfragen verworfen.
* **Aufräumen:** Verlässt ein Beteiligter den Server, wird die Anfrage aufgehoben.

### Hinweis zur Aufgabenstellung

In der Aufgabe ist sowohl für das **Ablehnen** als auch für das **Annehmen** der Befehl `/tpdeny`
angegeben. Da ein Befehl nicht beides tun kann, ist das Annehmen als `/tpaccept` umgesetzt – der
in Minecraft übliche Befehlsname.

---

## Sprachen

| Sprache | Datei | Auswahl |
| --- | --- | --- |
| Deutsch (Standard) | `plugins/TeleportRequest/lang/de.yml` | Client-Sprache `de*` oder Fallback |
| US-Englisch | `plugins/TeleportRequest/lang/en_US.yml` | Client-Sprache `en*` |

Die Sprache richtet sich nach der im Minecraft-Client eingestellten Sprache
(`language.use-player-locale: true`). Ist sie unbekannt oder nicht unterstützt, greift
`language.default` (Standard: `de`). Alle Texte liegen im MiniMessage-Format vor und können im
Plugin-Ordner angepasst werden; fehlende Schlüssel werden automatisch aus dem Jar ergänzt.

## Konfiguration (`config.yml`)

```yaml
request:
  timeout-seconds: 60   # 5 - 600
language:
  default: de           # de | en_US
  use-player-locale: true
```

## Berechtigungen

| Berechtigung | Standard |
| --- | --- |
| `teleportrequest.command.tpa` | alle |
| `teleportrequest.command.tpaccept` | alle |
| `teleportrequest.command.tpdeny` | alle |
| `teleportrequest.command.tpignore` | alle |
| `teleportrequest.command.admin` | Operatoren |

---

## Build

Voraussetzung: JDK 25 (Paper 26.2 setzt Java 25 voraus).

```bash
./gradlew build
```

Das fertige Plugin liegt anschließend unter `build/libs/TeleportRequest-<version>.jar` und wird
einfach in den `plugins/`-Ordner des Servers kopiert.

Ohne lokal installiertes JDK genügt Docker:

```bash
docker run --rm -v "$PWD":/app -w /app gradle:jdk25 gradle --no-daemon build
```

## Tests

Die Fachlogik (`TeleportRequestService`) ist frei von Bukkit-Abhängigkeiten und wird mit JUnit 5
über eine steuerbare Uhr getestet – inklusive Ablauf nach 60 Sekunden, Doppelanfragen,
Mehrfachanfragen und Aufräumen beim Verlassen des Servers.

```bash
./gradlew test
```

---

## Aufbau

```
src/main/java/dev/trask/teleportrequest/
├── TeleportRequestPlugin.java     # Einstiegspunkt, Task für Ablauf, Befehlsregistrierung
├── command/                       # Brigadier-Befehle (/tpa, /tpaccept, /tpdeny, /tpignore, Admin)
├── config/PluginSettings.java     # typsichere Sicht auf config.yml
├── i18n/MessageService.java       # Sprachdateien, Client-Sprache, MiniMessage
├── ignore/                        # Ignorieren-Liste (Schnittstelle + YAML-Persistenz)
├── listener/                      # Aufräumen beim Verlassen des Servers
└── request/                       # Fachlogik der Anfragen (ohne Bukkit, unit-getestet)
```

Die Befehle nutzen die moderne **Brigadier-Command-API** von Paper (Registrierung über den
`LifecycleEventManager`, daher `paper-plugin.yml` ohne `commands`-Abschnitt).

---

## Branching-Strategie

Verwendet wird ein an **Git Flow** angelehnter Ablauf:

| Branch | Zweck |
| --- | --- |
| `main` | Nur veröffentlichte, getaggte Stände (`v1.0.0`). |
| `develop` | Integrationsbranch, immer lauffähig. |
| `feature/*` | Je Fachfunktion ein Branch, per `--no-ff` nach `develop` gemerged. |
| `release/*` | Versionsstand einfrieren, danach Merge nach `main` **und** `develop`. |

Umgesetzte Feature-Branches:

* `feature/project-setup`
* `feature/teleport-requests`
* `feature/localization`
* `feature/ignore-persistence`
* `feature/commands`

Commit-Nachrichten folgen **Conventional Commits** (`feat:`, `fix:`, `docs:`, `test:`, `ci:`).

## Kompatibilität

* Paper **26.2** (`paper-api:26.2.build.91-stable`), Java 25
* Nur Paper-API, keine weiteren Laufzeitabhängigkeiten
* Hinweis: Läuft bereits **EssentialsX** auf dem Server, belegt dieses `/tpa`, `/tpaccept`,
  `/tpdeny` und `/tpignore`. In dem Fall die Befehle dort unter `disabled-commands` eintragen –
  alternativ sind die Befehle dieses Plugins immer über `/teleportrequest:tpa` usw. erreichbar.
