package dev.trask.teleportrequest;

import dev.trask.teleportrequest.command.AdminCommand;
import dev.trask.teleportrequest.command.TpAcceptCommand;
import dev.trask.teleportrequest.command.TpDenyCommand;
import dev.trask.teleportrequest.command.TpIgnoreCommand;
import dev.trask.teleportrequest.command.TpaCommand;
import dev.trask.teleportrequest.config.PluginSettings;
import dev.trask.teleportrequest.i18n.MessageService;
import dev.trask.teleportrequest.ignore.IgnoreRepository;
import dev.trask.teleportrequest.ignore.YamlIgnoreRepository;
import dev.trask.teleportrequest.listener.PlayerConnectionListener;
import dev.trask.teleportrequest.request.TeleportRequest;
import dev.trask.teleportrequest.request.TeleportRequestService;
import io.papermc.paper.plugin.lifecycle.event.LifecycleEventManager;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import java.io.File;
import java.time.Clock;
import java.util.List;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Hauptklasse des Plugins.
 *
 * <p>Stellt eine Teleportanfrage-Mechanik zwischen zwei Spielern bereit:
 * {@code /tpa}, {@code /tpaccept}, {@code /tpdeny} und {@code /tpignore}.</p>
 */
@SuppressWarnings("UnstableApiUsage")
public final class TeleportRequestPlugin extends JavaPlugin {

    /** Intervall des Aufräum-Tasks in Ticks (1 Sekunde). */
    private static final long EXPIRY_CHECK_INTERVAL_TICKS = 20L;

    private PluginSettings settings;
    private MessageService messages;
    private TeleportRequestService requests;
    private YamlIgnoreRepository ignores;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        this.settings = PluginSettings.from(getConfig());

        this.messages = MessageService.load(this, this.settings.defaultLanguage(), this.settings.usePlayerLanguage());
        this.requests = new TeleportRequestService(Clock.systemUTC(), this.settings.requestTimeout());
        this.ignores = new YamlIgnoreRepository(new File(getDataFolder(), "ignored-players.yml"), getSLF4JLogger());
        this.ignores.load();

        getServer().getPluginManager()
                .registerEvents(new PlayerConnectionListener(this.requests, this.messages), this);

        getServer().getScheduler()
                .runTaskTimer(this, this::expireRequests, EXPIRY_CHECK_INTERVAL_TICKS, EXPIRY_CHECK_INTERVAL_TICKS);

        registerCommands();

        getSLF4JLogger().info(
                "Teleportanfragen aktiv (Zeitfenster: {} Sekunden, Standardsprache: {}).",
                this.settings.requestTimeout().toSeconds(),
                this.settings.defaultLanguage());
    }

    @Override
    public void onDisable() {
        if (this.ignores != null) {
            this.ignores.save();
        }
    }

    /**
     * Lädt Konfiguration und Sprachdateien neu.
     */
    public void reload() {
        reloadConfig();
        this.settings = PluginSettings.from(getConfig());
        this.messages.configure(this.settings.defaultLanguage(), this.settings.usePlayerLanguage());
        this.messages.reload();
        this.requests.timeout(this.settings.requestTimeout());
        this.ignores.load();
    }

    public MessageService messages() {
        return this.messages;
    }

    public TeleportRequestService requests() {
        return this.requests;
    }

    public IgnoreRepository ignores() {
        return this.ignores;
    }

    private void registerCommands() {
        final TpaCommand tpa = new TpaCommand(this.messages, this.requests, this.ignores);
        final TpAcceptCommand accept = new TpAcceptCommand(this.messages, this.requests);
        final TpDenyCommand deny = new TpDenyCommand(this.messages, this.requests);
        final TpIgnoreCommand ignore = new TpIgnoreCommand(this.messages, this.ignores, this.requests);
        final AdminCommand admin = new AdminCommand(this);

        final LifecycleEventManager<org.bukkit.plugin.Plugin> lifecycle = getLifecycleManager();
        lifecycle.registerEventHandler(LifecycleEvents.COMMANDS, event -> {
            final var registrar = event.registrar();
            registrar.register(tpa.node(), "Sendet eine Teleportanfrage an einen Spieler.", List.of("tpask"));
            registrar.register(accept.node(), "Nimmt eine Teleportanfrage an.", List.of("tpyes"));
            registrar.register(deny.node(), "Lehnt eine Teleportanfrage ab.", List.of("tpno"));
            registrar.register(ignore.node(), "Blockiert oder erlaubt eingehende Teleportanfragen.", List.of());
            registrar.register(admin.node(), "Verwaltung des TeleportRequest-Plugins.", List.of("tprequest"));
        });
    }

    /**
     * Entfernt abgelaufene Anfragen und informiert beide Beteiligten.
     */
    private void expireRequests() {
        for (final TeleportRequest request : this.requests.removeExpired()) {
            final Player sender = Bukkit.getPlayer(request.sender());
            final Player target = Bukkit.getPlayer(request.target());

            if (sender != null) {
                this.messages.send(
                        sender,
                        "request.expired-sender",
                        Placeholder.unparsed("player", target == null ? "?" : target.getName()));
            }
            if (target != null) {
                this.messages.send(
                        target,
                        "request.expired-target",
                        Placeholder.unparsed("player", sender == null ? "?" : sender.getName()));
            }
        }
    }
}
