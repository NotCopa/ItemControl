package dev.nocopa.itemcontrol.gui;

import dev.nocopa.itemcontrol.ItemControlPlugin;
import dev.nocopa.itemcontrol.service.Messages;
import dev.nocopa.itemcontrol.util.Items;
import dev.nocopa.itemcontrol.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

public final class ConfirmMenu extends ControlHolder {

    public static final int SIZE = 27;
    public static final int YES = 11;
    public static final int CENTER = 13;
    public static final int NO = 15;

    private final ConfirmAction action;

    public ConfirmMenu(ItemControlPlugin plugin, ConfirmAction action, int count) {
        this.action = action;
        Messages messages = plugin.messages();
        inventory = Bukkit.createInventory(this, SIZE, Text.color(messages.gui("titles.confirm")));
        ItemStack pane = Items.pane(plugin);
        for (int i = 0; i < SIZE; i++) {
            inventory.setItem(i, pane);
        }
        String description = messages.gui("descriptions." + action.key()).replace("%count%", String.valueOf(count));
        inventory.setItem(YES, Items.named(Material.LIME_CONCRETE, messages.gui("buttons.yes")));
        inventory.setItem(CENTER, Items.named(Material.PAPER, messages.gui("buttons.question"), description));
        inventory.setItem(NO, Items.named(Material.RED_CONCRETE, messages.gui("buttons.no")));
    }

    public ConfirmAction action() {
        return action;
    }
}
