package dev.trask.teleportrequest.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.tree.LiteralCommandNode;
import dev.trask.teleportrequest.TeleportRequestPlugin;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;

/**
 * {@code /teleportrequest reload|version} – Administrationsbefehl des Plugins.
 */
@SuppressWarnings("UnstableApiUsage")
public final class AdminCommand {

    public static final String PERMISSION = "teleportrequest.command.admin";

    private final TeleportRequestPlugin plugin;

    public AdminCommand(final TeleportRequestPlugin plugin) {
        this.plugin = plugin;
    }

    public LiteralCommandNode<CommandSourceStack> node() {
        return Commands.literal("teleportrequest")
                .requires(source -> source.getSender().hasPermission(PERMISSION))
                .then(Commands.literal("reload").executes(context -> {
                    this.plugin.reload();
                    this.plugin.messages().send(context.getSource().getSender(), "admin.reloaded");
                    return Command.SINGLE_SUCCESS;
                }))
                .then(Commands.literal("version").executes(context -> {
                    this.plugin.messages().send(
                            context.getSource().getSender(),
                            "admin.version",
                            Placeholder.unparsed("version", this.plugin.getPluginMeta().getVersion()));
                    return Command.SINGLE_SUCCESS;
                }))
                .executes(context -> {
                    this.plugin.messages().send(context.getSource().getSender(), "admin.usage");
                    return Command.SINGLE_SUCCESS;
                })
                .build();
    }
}
