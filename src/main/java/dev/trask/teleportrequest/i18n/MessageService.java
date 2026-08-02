package dev.trask.teleportrequest.i18n;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Übersetzt Nachrichtenschlüssel in fertige {@link Component}s.
 *
 * <p>Unterstützt werden Deutsch ({@code de}, Standard) und US-Englisch ({@code en_US}). Für
 * Spieler wird – sofern in der Konfiguration aktiviert – die im Client eingestellte Sprache
 * verwendet, ansonsten die Standardsprache. Die Sprachdateien werden in den Plugin-Ordner
 * kopiert und können dort angepasst werden; fehlende Schlüssel werden aus der im Jar
 * enthaltenen Fassung ergänzt.</p>
 */
public final class MessageService {

    /** Standardsprache laut Aufgabenstellung. */
    public static final String GERMAN = "de";

    /** Zweite unterstützte Sprache. */
    public static final String US_ENGLISH = "en_US";

    private static final List<String> SUPPORTED = List.of(GERMAN, US_ENGLISH);
    private static final String PREFIX_KEY = "prefix";

    private final MiniMessage miniMessage = MiniMessage.miniMessage();
    private final Map<String, YamlConfiguration> bundles = new LinkedHashMap<>();

    private final JavaPlugin plugin;

    private volatile String defaultLanguage;
    private volatile boolean usePlayerLocale;

    private MessageService(final JavaPlugin plugin) {
        this.plugin = plugin;
    }

    /**
     * Erstellt den Dienst und lädt alle Sprachdateien.
     */
    public static MessageService load(
            final JavaPlugin plugin, final String defaultLanguage, final boolean usePlayerLocale) {
        final MessageService service = new MessageService(plugin);
        service.configure(defaultLanguage, usePlayerLocale);
        service.reload();
        return service;
    }

    /**
     * Übernimmt geänderte Spracheinstellungen, ohne die Instanz auszutauschen – die bereits
     * registrierten Befehle halten eine Referenz auf diesen Dienst.
     */
    public void configure(final String defaultLanguage, final boolean usePlayerLocale) {
        this.defaultLanguage = SUPPORTED.contains(defaultLanguage) ? defaultLanguage : GERMAN;
        this.usePlayerLocale = usePlayerLocale;
    }

    /**
     * Lädt alle Sprachdateien neu von der Festplatte.
     */
    public void reload() {
        this.bundles.clear();

        for (final String language : SUPPORTED) {
            final String resourcePath = "lang/" + language + ".yml";
            final File target = new File(this.plugin.getDataFolder(), resourcePath);
            if (!target.exists()) {
                this.plugin.saveResource(resourcePath, false);
            }

            final YamlConfiguration configuration = YamlConfiguration.loadConfiguration(target);
            applyJarDefaults(configuration, resourcePath);
            this.bundles.put(language, configuration);
        }
    }

    /**
     * Übersetzt einen Schlüssel für den Empfänger – ohne Präfix.
     */
    public Component get(final CommandSender recipient, final String key, final TagResolver... placeholders) {
        return this.miniMessage.deserialize(raw(languageOf(recipient), key), placeholders);
    }

    /**
     * Sendet eine Nachricht inklusive Plugin-Präfix an den Empfänger.
     */
    public void send(final CommandSender recipient, final String key, final TagResolver... placeholders) {
        final String language = languageOf(recipient);
        final Component message = this.miniMessage.deserialize(raw(language, key), placeholders);
        recipient.sendMessage(this.miniMessage.deserialize(raw(language, PREFIX_KEY)).append(message));
    }

    /**
     * @return der reine, unformatierte Text eines Schlüssels in der Sprache des Empfängers
     */
    public String rawFor(final CommandSender recipient, final String key) {
        return raw(languageOf(recipient), key);
    }

    /**
     * Ermittelt die zu verwendende Sprache: Client-Sprache des Spielers, sonst Standardsprache.
     */
    public String languageOf(final CommandSender recipient) {
        if (!this.usePlayerLocale || !(recipient instanceof Player player)) {
            return this.defaultLanguage;
        }

        final Locale locale = player.locale();
        if (locale == null) {
            return this.defaultLanguage;
        }

        return switch (locale.getLanguage()) {
            case "de" -> GERMAN;
            case "en" -> US_ENGLISH;
            default -> this.defaultLanguage;
        };
    }

    private String raw(final String language, final String key) {
        final YamlConfiguration bundle = this.bundles.get(language);
        if (bundle != null) {
            final String value = bundle.getString(key);
            if (value != null) {
                return value;
            }
        }

        final YamlConfiguration fallback = this.bundles.get(GERMAN);
        final String value = fallback == null ? null : fallback.getString(key);
        if (value != null) {
            return value;
        }

        this.plugin.getSLF4JLogger().warn("Fehlender Nachrichtenschlüssel: {}", key);
        return "<red>" + key;
    }

    private void applyJarDefaults(final YamlConfiguration configuration, final String resourcePath) {
        final InputStream stream = this.plugin.getResource(resourcePath);
        if (stream == null) {
            return;
        }

        try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            configuration.setDefaults(YamlConfiguration.loadConfiguration(reader));
        } catch (final IOException exception) {
            this.plugin.getSLF4JLogger().warn("Sprachdatei {} konnte nicht gelesen werden.", resourcePath, exception);
        }
    }
}
