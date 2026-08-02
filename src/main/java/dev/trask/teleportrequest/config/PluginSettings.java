package dev.trask.teleportrequest.config;

import java.time.Duration;
import org.bukkit.configuration.file.FileConfiguration;

/**
 * Typsichere Sicht auf {@code config.yml}.
 *
 * @param requestTimeout      Gültigkeitsdauer einer Anfrage (Standard: 60 Sekunden)
 * @param defaultLanguage     Sprachcode, der genutzt wird, wenn die Client-Sprache unbekannt ist
 * @param usePlayerLanguage   ob die im Client eingestellte Sprache berücksichtigt wird
 */
public record PluginSettings(Duration requestTimeout, String defaultLanguage, boolean usePlayerLanguage) {

    private static final int MIN_TIMEOUT_SECONDS = 5;
    private static final int MAX_TIMEOUT_SECONDS = 600;

    /**
     * Liest die Einstellungen aus der Konfiguration und begrenzt unplausible Werte.
     */
    public static PluginSettings from(final FileConfiguration configuration) {
        final int seconds = Math.clamp(
                configuration.getInt("request.timeout-seconds", 60),
                MIN_TIMEOUT_SECONDS,
                MAX_TIMEOUT_SECONDS);

        return new PluginSettings(
                Duration.ofSeconds(seconds),
                configuration.getString("language.default", "de"),
                configuration.getBoolean("language.use-player-locale", true));
    }
}
