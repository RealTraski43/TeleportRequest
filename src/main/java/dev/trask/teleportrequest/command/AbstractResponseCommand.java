package dev.trask.teleportrequest.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.mojang.brigadier.tree.LiteralCommandNode;
import dev.trask.teleportrequest.i18n.MessageService;
import dev.trask.teleportrequest.request.TeleportRequest;
import dev.trask.teleportrequest.request.TeleportRequestService;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.entity.Player;

/**
 * Gemeinsames Gerüst für {@code /tpaccept} und {@code /tpdeny}.
 *
 * <p>Beide Befehle unterscheiden sich nur darin, was mit der entnommenen Anfrage geschieht.
 * Ohne Argument wird die zuletzt eingegangene Anfrage verwendet, mit Argument die des
 * angegebenen Spielers.</p>
 */
@SuppressWarnings("UnstableApiUsage")
abstract class AbstractResponseCommand {

    protected final MessageService messages;
    protected final TeleportRequestService requests;

    protected AbstractResponseCommand(final MessageService messages, final TeleportRequestService requests) {
        this.messages = messages;
        this.requests = requests;
    }

    /** Name des Befehls, z. B. {@code tpaccept}. */
    protected abstract String name();

    /** Benötigte Berechtigung. */
    protected abstract String permission();

    /** Wird aufgerufen, sobald eine gültige Anfrage entnommen wurde. */
    protected abstract void onRequest(Player target, TeleportRequest request);

    public LiteralCommandNode<CommandSourceStack> node() {
        return Commands.literal(name())
                .requires(source -> source.getSender().hasPermission(permission()))
                .then(Commands.argument(CommandSupport.PLAYER_ARGUMENT, StringArgumentType.word())
                        .suggests(this::suggestRequesters)
                        .executes(context -> execute(
                                context, context.getArgument(CommandSupport.PLAYER_ARGUMENT, String.class))))
                .executes(context -> execute(context, null))
                .build();
    }

    private int execute(final CommandContext<CommandSourceStack> context, final String requesterName) {
        final Player player = CommandSupport.playerOf(context);
        if (player == null) {
            this.messages.send(context.getSource().getSender(), "error.players-only");
            return 0;
        }

        final Optional<TeleportRequest> request;
        if (requesterName == null) {
            request = this.requests.consumeLatest(player.getUniqueId());
            if (request.isEmpty()) {
                this.messages.send(player, "error.no-requests");
                return 0;
            }
        } else {
            final UUID requester = requesterUuid(player, requesterName);
            request = requester == null
                    ? Optional.empty()
                    : this.requests.consume(player.getUniqueId(), requester);
            if (request.isEmpty()) {
                this.messages.send(player, "error.no-request", Placeholder.unparsed("player", requesterName));
                return 0;
            }
        }

        onRequest(player, request.get());
        return Command.SINGLE_SUCCESS;
    }

    /**
     * Ermittelt die UUID des Anfragenden anhand des eingegebenen Namens – auch dann, wenn dieser
     * inzwischen offline ist, solange noch eine Anfrage von ihm vorliegt.
     */
    private UUID requesterUuid(final Player target, final String requesterName) {
        return this.requests.pendingFor(target.getUniqueId()).stream()
                .map(TeleportRequest::sender)
                .filter(uuid -> CommandSupport.nameOf(uuid).equalsIgnoreCase(requesterName))
                .findFirst()
                .orElse(null);
    }

    private CompletableFuture<Suggestions> suggestRequesters(
            final CommandContext<CommandSourceStack> context, final SuggestionsBuilder builder) {
        final Player player = CommandSupport.playerOf(context);
        if (player == null) {
            return builder.buildFuture();
        }

        return CommandSupport.suggestNames(
                this.requests.pendingFor(player.getUniqueId()).stream().map(TeleportRequest::sender), builder);
    }
}
