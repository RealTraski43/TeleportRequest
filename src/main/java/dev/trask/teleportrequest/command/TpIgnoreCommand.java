package dev.trask.teleportrequest.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import dev.trask.teleportrequest.i18n.MessageService;
import dev.trask.teleportrequest.ignore.IgnoreRepository;
import dev.trask.teleportrequest.request.TeleportRequestService;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import org.bukkit.entity.Player;

/**
 * {@code /tpignore [an|aus]} – blockiert bzw. erlaubt eingehende Teleportanfragen.
 *
 * <p>Ohne Argument wird der Status umgeschaltet. Die Einstellung wird persistent gespeichert und
 * überdauert damit einen Serverneustart.</p>
 */
@SuppressWarnings("UnstableApiUsage")
public final class TpIgnoreCommand {

    public static final String PERMISSION = "teleportrequest.command.tpignore";

    private final MessageService messages;
    private final IgnoreRepository ignores;
    private final TeleportRequestService requests;

    public TpIgnoreCommand(
            final MessageService messages,
            final IgnoreRepository ignores,
            final TeleportRequestService requests) {
        this.messages = messages;
        this.ignores = ignores;
        this.requests = requests;
    }

    public LiteralCommandNode<CommandSourceStack> node() {
        return Commands.literal("tpignore")
                .requires(source -> source.getSender().hasPermission(PERMISSION))
                .then(Commands.literal("an").executes(context -> apply(context, Boolean.TRUE)))
                .then(Commands.literal("on").executes(context -> apply(context, Boolean.TRUE)))
                .then(Commands.literal("aus").executes(context -> apply(context, Boolean.FALSE)))
                .then(Commands.literal("off").executes(context -> apply(context, Boolean.FALSE)))
                .executes(context -> apply(context, null))
                .build();
    }

    /**
     * @param desired gewünschter Zustand oder {@code null} zum Umschalten
     */
    private int apply(final CommandContext<CommandSourceStack> context, final Boolean desired) {
        final Player player = CommandSupport.playerOf(context);
        if (player == null) {
            this.messages.send(context.getSource().getSender(), "error.players-only");
            return 0;
        }

        final boolean ignoring;
        if (desired == null) {
            ignoring = this.ignores.toggle(player.getUniqueId());
        } else {
            ignoring = desired;
            this.ignores.set(player.getUniqueId(), ignoring);
        }

        if (ignoring) {
            // Offene Anfragen verfallen sofort, damit keine ungewollten Teleports zurückbleiben.
            this.requests.removeAllInvolving(player.getUniqueId());
            this.messages.send(player, "ignore.enabled");
        } else {
            this.messages.send(player, "ignore.disabled");
        }

        return Command.SINGLE_SUCCESS;
    }
}
