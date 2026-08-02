package dev.trask.teleportrequest.command;

import dev.trask.teleportrequest.i18n.MessageService;
import dev.trask.teleportrequest.request.TeleportRequest;
import dev.trask.teleportrequest.request.TeleportRequestService;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/**
 * {@code /tpdeny [spieler]} – lehnt eine eingegangene Teleportanfrage ab.
 */
public final class TpDenyCommand extends AbstractResponseCommand {

    public static final String PERMISSION = "teleportrequest.command.tpdeny";

    public TpDenyCommand(final MessageService messages, final TeleportRequestService requests) {
        super(messages, requests);
    }

    @Override
    protected String name() {
        return "tpdeny";
    }

    @Override
    protected String permission() {
        return PERMISSION;
    }

    @Override
    protected void onRequest(final Player target, final TeleportRequest request) {
        final String requesterName = CommandSupport.nameOf(request.sender());
        this.messages.send(target, "request.denied-target", Placeholder.unparsed("player", requesterName));

        final Player requester = Bukkit.getPlayer(request.sender());
        if (requester != null && requester.isOnline()) {
            this.messages.send(requester, "request.denied-sender", Placeholder.unparsed("player", target.getName()));
        }
    }
}
