package dev.trask.teleportrequest.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import dev.trask.teleportrequest.i18n.MessageService;
import dev.trask.teleportrequest.ignore.IgnoreRepository;
import dev.trask.teleportrequest.request.RequestResult;
import dev.trask.teleportrequest.request.TeleportRequestService;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.entity.Player;

/**
 * {@code /tpa <spieler>} – sendet eine Teleportanfrage an einen online befindlichen Spieler.
 */
@SuppressWarnings("UnstableApiUsage")
public final class TpaCommand {

    public static final String PERMISSION = "teleportrequest.command.tpa";

    private final MessageService messages;
    private final TeleportRequestService requests;
    private final IgnoreRepository ignores;

    public TpaCommand(
            final MessageService messages,
            final TeleportRequestService requests,
            final IgnoreRepository ignores) {
        this.messages = messages;
        this.requests = requests;
        this.ignores = ignores;
    }

    public LiteralCommandNode<CommandSourceStack> node() {
        return Commands.literal("tpa")
                .requires(source -> source.getSender().hasPermission(PERMISSION))
                .then(Commands.argument(CommandSupport.PLAYER_ARGUMENT, StringArgumentType.word())
                        .suggests(CommandSupport::suggestOnlinePlayers)
                        .executes(this::execute))
                .executes(context -> {
                    this.messages.send(context.getSource().getSender(), "usage.tpa");
                    return Command.SINGLE_SUCCESS;
                })
                .build();
    }

    private int execute(final CommandContext<CommandSourceStack> context) {
        final Player sender = CommandSupport.playerOf(context);
        if (sender == null) {
            this.messages.send(context.getSource().getSender(), "error.players-only");
            return 0;
        }

        final String rawName = context.getArgument(CommandSupport.PLAYER_ARGUMENT, String.class);
        final Player target = CommandSupport.onlinePlayer(rawName);
        if (target == null || !sender.canSee(target)) {
            this.messages.send(sender, "error.player-not-found", Placeholder.unparsed("player", rawName));
            return 0;
        }

        if (sender.equals(target)) {
            this.messages.send(sender, "error.self-request");
            return 0;
        }

        if (this.ignores.isIgnoring(target.getUniqueId())) {
            this.messages.send(sender, "error.target-ignoring", Placeholder.unparsed("player", target.getName()));
            return 0;
        }

        final RequestResult result = this.requests.create(sender.getUniqueId(), target.getUniqueId());
        switch (result) {
            case SELF_REQUEST -> this.messages.send(sender, "error.self-request");
            case ALREADY_PENDING -> this.messages.send(
                    sender, "error.already-pending", Placeholder.unparsed("player", target.getName()));
            case CREATED -> announce(sender, target);
        }

        return result == RequestResult.CREATED ? Command.SINGLE_SUCCESS : 0;
    }

    private void announce(final Player sender, final Player target) {
        final long seconds = this.requests.timeout().toSeconds();

        this.messages.send(
                sender,
                "request.sent",
                Placeholder.unparsed("player", target.getName()),
                Placeholder.unparsed("seconds", String.valueOf(seconds)));

        this.messages.send(
                target,
                "request.received",
                Placeholder.unparsed("player", sender.getName()),
                Placeholder.unparsed("seconds", String.valueOf(seconds)),
                Placeholder.component("accept_button", button(target, sender.getName(), "accept", "/tpaccept ")),
                Placeholder.component("deny_button", button(target, sender.getName(), "deny", "/tpdeny ")));
    }

    /**
     * Baut einen anklickbaren Knopf, der den passenden Befehl ausführt.
     */
    private Component button(final Player viewer, final String requester, final String key, final String command) {
        return this.messages.get(viewer, "button." + key)
                .clickEvent(ClickEvent.runCommand(command + requester))
                .hoverEvent(HoverEvent.showText(this.messages.get(viewer, "button." + key + "-hover")));
    }
}
