package dev.trask.teleportrequest.command;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

/**
 * Gemeinsame Hilfsmethoden für alle Befehle dieses Plugins.
 */
@SuppressWarnings("UnstableApiUsage")
final class CommandSupport {

    static final String PLAYER_ARGUMENT = "spieler";

    private CommandSupport() {
    }

    /**
     * @return der ausführende Spieler oder {@code null}, wenn der Befehl nicht von einem
     *         Spieler (z. B. von der Konsole) ausgeführt wurde
     */
    static @Nullable Player playerOf(final CommandContext<CommandSourceStack> context) {
        return context.getSource().getSender() instanceof Player player ? player : null;
    }

    /**
     * Schlägt alle für den Ausführenden sichtbaren Spieler außer ihm selbst vor.
     */
    static CompletableFuture<Suggestions> suggestOnlinePlayers(
            final CommandContext<CommandSourceStack> context, final SuggestionsBuilder builder) {
        final Player viewer = playerOf(context);
        final Stream<String> names = Bukkit.getOnlinePlayers().stream()
                .filter(online -> viewer == null || (!online.equals(viewer) && viewer.canSee(online)))
                .map(Player::getName);

        return suggest(names, builder);
    }

    /**
     * Schlägt die Namen der übergebenen Spieler-UUIDs vor.
     */
    static CompletableFuture<Suggestions> suggestNames(
            final Stream<UUID> players, final SuggestionsBuilder builder) {
        return suggest(players.map(CommandSupport::nameOf), builder);
    }

    /**
     * Löst einen eingegebenen Spielernamen auf einen online befindlichen Spieler auf.
     */
    static @Nullable Player onlinePlayer(final String name) {
        return Bukkit.getPlayerExact(name);
    }

    /**
     * @return der zuletzt bekannte Name der UUID, notfalls die UUID selbst
     */
    static String nameOf(final UUID uuid) {
        final Player online = Bukkit.getPlayer(uuid);
        if (online != null) {
            return online.getName();
        }

        final OfflinePlayer offline = Bukkit.getOfflinePlayer(uuid);
        final String name = offline.getName();
        return name == null ? uuid.toString() : name;
    }

    private static CompletableFuture<Suggestions> suggest(
            final Stream<String> candidates, final SuggestionsBuilder builder) {
        final String typed = builder.getRemaining().toLowerCase(Locale.ROOT);
        candidates.filter(name -> name.toLowerCase(Locale.ROOT).startsWith(typed))
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .forEach(builder::suggest);
        return builder.buildFuture();
    }
}
