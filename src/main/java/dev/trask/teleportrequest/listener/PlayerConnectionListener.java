package dev.trask.teleportrequest.listener;

import dev.trask.teleportrequest.i18n.MessageService;
import dev.trask.teleportrequest.request.TeleportRequest;
import dev.trask.teleportrequest.request.TeleportRequestService;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * Räumt offene Anfragen auf, sobald ein beteiligter Spieler den Server verlässt.
 */
public final class PlayerConnectionListener implements Listener {

    private final TeleportRequestService requests;
    private final MessageService messages;

    public PlayerConnectionListener(final TeleportRequestService requests, final MessageService messages) {
        this.requests = requests;
        this.messages = messages;
    }

    @EventHandler
    public void onQuit(final PlayerQuitEvent event) {
        final Player quitting = event.getPlayer();

        for (final TeleportRequest request : this.requests.removeAllInvolving(quitting.getUniqueId())) {
            final boolean quitterWasSender = request.sender().equals(quitting.getUniqueId());
            final Player other = Bukkit.getPlayer(quitterWasSender ? request.target() : request.sender());
            if (other == null) {
                continue;
            }

            this.messages.send(
                    other, "request.cancelled-quit", Placeholder.unparsed("player", quitting.getName()));
        }
    }
}
