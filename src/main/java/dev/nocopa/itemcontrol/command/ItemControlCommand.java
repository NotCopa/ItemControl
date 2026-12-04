package dev.nocopa.itemcontrol.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import dev.nocopa.itemcontrol.ItemControlPlugin;
import dev.nocopa.itemcontrol.util.Text;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.concurrent.CompletableFuture;

public final class ItemControlCommand {

    private interface Handler {
        void handle(CommandSender sender, String note);
    }

    private final ItemControlPlugin plugin;

    public ItemControlCommand(ItemControlPlugin plugin) {
        this.plugin = plugin;
    }

    public LiteralCommandNode<CommandSourceStack> build() {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("itemcontrol")
                .requires(source -> source.getSender().hasPermission("itemcontrol.admin"))
                .executes(context -> {
                    openMenu(context.getSource().getSender(), "");
                    return Command.SINGLE_SUCCESS;
                });
        root.then(sub("menu", this::openMenu));
        root.then(sub("info", this::openInfo));
        root.then(sub("delete", this::openDelete));
        root.then(sub("reload", this::reload));
        root.then(sub("help", this::help));
        return root.build();
    }

    private LiteralArgumentBuilder<CommandSourceStack> sub(String name, Handler handler) {
        return Commands.literal(name)
                .executes(context -> {
                    handler.handle(context.getSource().getSender(), "");
                    return Command.SINGLE_SUCCESS;
                })
                .then(Commands.argument("note", StringArgumentType.greedyString())
                        .suggests(this::suggestNotes)
                        .executes(context -> {
                            String note = StringArgumentType.getString(context, "note");
                            handler.handle(context.getSource().getSender(), note);
                            return Command.SINGLE_SUCCESS;
                        }));
    }

    private CompletableFuture<Suggestions> suggestNotes(CommandContext<CommandSourceStack> context, SuggestionsBuilder builder) {
        String typed = builder.getRemainingLowerCase();
        for (String suggestion : plugin.getConfig().getStringList("settings.note-suggestions")) {
            if (suggestion.toLowerCase().startsWith(typed)) {
                builder.suggest(suggestion);
            }
        }
        return builder.buildFuture();
    }

    private Player requirePlayer(CommandSender sender) {
        if (sender instanceof Player player) {
            return player;
        }
        plugin.messages().send(sender, "player-only");
        return null;
    }

    private void openMenu(CommandSender sender, String note) {
        Player player = requirePlayer(sender);
        if (player != null) {
            plugin.menus().openAdd(player);
        }
    }

    private void openInfo(CommandSender sender, String note) {
        Player player = requirePlayer(sender);
        if (player != null) {
            plugin.menus().openInfo(player);
        }
    }

    private void openDelete(CommandSender sender, String note) {
        Player player = requirePlayer(sender);
        if (player != null) {
            plugin.menus().openDelete(player);
        }
    }

    private void reload(CommandSender sender, String note) {
        plugin.reloadAll();
        plugin.actionLog().write(sender.getName(), "reload", note);
        plugin.messages().send(sender, "reloaded");
    }

    private void help(CommandSender sender, String note) {
        for (String line : plugin.getConfig().getStringList("messages.help")) {
            sender.sendMessage(Text.color(line));
        }
    }
}
