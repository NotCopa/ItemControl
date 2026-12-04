package dev.nocopa.itemcontrol.gui;

import dev.nocopa.itemcontrol.ItemControlPlugin;
import dev.nocopa.itemcontrol.service.Messages;
import dev.nocopa.itemcontrol.util.Items;
import dev.nocopa.itemcontrol.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

public final class AddMenu extends ControlHolder {

    public static final int SIZE = 54;
    public static final int RESET = 48;
    public static final int INFO = 49;
    public static final int CONFIRM = 50;
    public static final int[] INNER = buildInner();

    private static int[] buildInner() {
        int[] slots = new int[28];
        int index = 0;
        for (int row = 1; row <= 4; row++) {
            for (int col = 1; col <= 7; col++) {
                slots[index++] = row * 9 + col;
            }
        }
        return slots;
    }

    public static boolean isInner(int slot) {
        if (slot < 0 || slot >= SIZE) {
            return false;
        }
        int row = slot / 9;
        int col = slot % 9;
        return row >= 1 && row <= 4 && col >= 1 && col <= 7;
    }

    public static ItemStack[] drain(Inventory inventory) {
        ItemStack[] drained = new ItemStack[INNER.length];
        for (int i = 0; i < INNER.length; i++) {
            ItemStack stack = inventory.getItem(INNER[i]);
            if (stack != null && !stack.getType().isAir()) {
                drained[i] = stack;
            }
            inventory.setItem(INNER[i], null);
        }
        return drained;
    }

    public AddMenu(ItemControlPlugin plugin, ItemStack[] stage) {
        Messages messages = plugin.messages();
        inventory = Bukkit.createInventory(this, SIZE, Text.color(messages.gui("titles.add")));
        ItemStack pane = Items.pane(plugin);
        for (int i = 0; i < SIZE; i++) {
            if (!isInner(i)) {
                inventory.setItem(i, pane);
            }
        }
        inventory.setItem(RESET, Items.named(Material.RED_CONCRETE,
                messages.gui("buttons.reset"), messages.gui("lore.reset")));
        inventory.setItem(INFO, Items.named(Material.PAPER,
                messages.gui("buttons.add-info"), messages.gui("lore.add-info")));
        inventory.setItem(CONFIRM, Items.named(Material.LIME_CONCRETE,
                messages.gui("buttons.confirm"), messages.gui("lore.confirm")));
        for (int i = 0; i < INNER.length; i++) {
            if (stage[i] != null) {
                inventory.setItem(INNER[i], stage[i]);
            }
        }
    }
}
