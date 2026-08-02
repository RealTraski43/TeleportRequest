package dev.trask.teleportrequest.command;

import dev.trask.teleportrequest.i18n.MessageService;
import dev.trask.teleportrequest.request.TeleportRequest;
import dev.trask.teleportrequest.request.TeleportRequestService;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerTeleportEvent;

/**
 * {@code /tpaccept [spieler]} – nimmt eine eingegangene Teleportanfrage an und teleportiert den
 * anfragenden Spieler zum Ziel.
 *
 * <p>Hinweis: In der Aufgabenstellung ist für das Annehmen versehentlich ebenfalls
 * {@code /tpdeny} angegeben. Umgesetzt ist der übliche Befehl {@code /tpaccept}.</p>
 */
public final class TpAcceptCommand extends AbstractResponseCommand {

    public static final String PERMISSION = "teleportrequest.command.tpaccept";

    public TpAcceptCommand(final MessageService messages, final TeleportRequestService requests) {
        super(messages, requests);
    }

    @Override
    protected String name() {
        return "tpaccept";
    }

    @Override
    protected String permission() {
        return PERMISSION;
    }

    @Override
    protected void onRequest(final Player target, final TeleportRequest request) {
        final Player requester = Bukkit.getPlayer(request.sender());
        if (requester == null || !requester.isOnline()) {
            this.messages.send(
                    target,
                    "error.requester-offline",
                    Placeholder.unparsed("player", CommandSupport.nameOf(request.sender())));
            return;
        }

        this.messages.send(target, "request.accepted-target", Placeholder.unparsed("player", requester.getName()));
        this.messages.send(requester, "request.accepted-sender", Placeholder.unparsed("player", target.getName()));

        requester.teleportAsync(target.getLocation(), PlayerTeleportEvent.TeleportCause.COMMAND)
                .thenAccept(success -> {
                    if (!success) {
                        this.messages.send(requester, "error.teleport-failed");
                    }
                });
    }
}
