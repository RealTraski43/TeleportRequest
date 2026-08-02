package dev.trask.teleportrequest.ignore;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.configuration.file.YamlConfiguration;
import org.slf4j.Logger;

/**
 * Persistiert die Ignorieren-Liste in {@code ignored-players.yml} im Plugin-Ordner.
 *
 * <p>Der Zustand wird beim Start geladen und bei jeder Änderung sowie beim Herunterfahren
 * geschrieben, damit die Einstellung einen Serverneustart überdauert.</p>
 */
public final class YamlIgnoreRepository implements IgnoreRepository {

    private static final String KEY = "ignoring";

    private final Set<UUID> ignoring = ConcurrentHashMap.newKeySet();

    private final File file;
    private final Logger logger;

    public YamlIgnoreRepository(final File file, final Logger logger) {
        this.file = file;
        this.logger = logger;
    }

    /**
     * Lädt den gespeicherten Zustand von der Festplatte.
     */
    public void load() {
        this.ignoring.clear();
        if (!this.file.exists()) {
            return;
        }

        final YamlConfiguration configuration = YamlConfiguration.loadConfiguration(this.file);
        final List<String> stored = configuration.getStringList(KEY);
        for (final String raw : stored) {
            try {
                this.ignoring.add(UUID.fromString(raw));
            } catch (final IllegalArgumentException exception) {
                this.logger.warn("Ungültige UUID in {} wird ignoriert: {}", this.file.getName(), raw);
            }
        }
    }

    @Override
    public boolean isIgnoring(final UUID player) {
        return this.ignoring.contains(player);
    }

    @Override
    public boolean toggle(final UUID player) {
        final boolean nowIgnoring;
        if (this.ignoring.contains(player)) {
            this.ignoring.remove(player);
            nowIgnoring = false;
        } else {
            this.ignoring.add(player);
            nowIgnoring = true;
        }
        save();
        return nowIgnoring;
    }

    @Override
    public void set(final UUID player, final boolean shouldIgnore) {
        if (shouldIgnore) {
            this.ignoring.add(player);
        } else {
            this.ignoring.remove(player);
        }
        save();
    }

    @Override
    public Set<UUID> ignoring() {
        return Set.copyOf(this.ignoring);
    }

    @Override
    public void save() {
        final YamlConfiguration configuration = new YamlConfiguration();
        configuration.set(KEY, this.ignoring.stream().map(UUID::toString).toList());

        try {
            final File parent = this.file.getParentFile();
            if (parent != null && !parent.exists() && !parent.mkdirs()) {
                this.logger.warn("Konnte Verzeichnis {} nicht anlegen.", parent.getAbsolutePath());
            }
            configuration.save(this.file);
        } catch (final IOException exception) {
            this.logger.error("Ignorieren-Liste konnte nicht gespeichert werden.", exception);
        }
    }
}
