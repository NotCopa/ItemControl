package dev.nocopa.itemcontrol.service;

import dev.nocopa.itemcontrol.ItemControlPlugin;
import dev.nocopa.itemcontrol.util.Text;
import org.bukkit.command.CommandSender;

public final class Messages {

    private final ItemControlPlugin plugin;

    public Messages(ItemControlPlugin plugin) {
        this.plugin = plugin;
    }

    public String raw(String key) {
        return plugin.getConfig().getString("messages." + key, key);
    }

    public String format(String key, String... pairs) {
        String value = raw(key);
        for (int i = 0; i + 1 < pairs.length; i += 2) {
            value = value.replace(pairs[i], pairs[i + 1]);
        }
        return value;
    }

    public void send(CommandSender target, String key, String... pairs) {
        target.sendMessage(Text.color(raw("prefix") + format(key, pairs)));
    }

    public String gui(String path) {
        return plugin.getConfig().getString("gui." + path, path);
    }
}
