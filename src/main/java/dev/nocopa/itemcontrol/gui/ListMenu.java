package dev.nocopa.itemcontrol.gui;

import dev.nocopa.itemcontrol.ItemControlPlugin;
import dev.nocopa.itemcontrol.service.Messages;
import dev.nocopa.itemcontrol.util.Items;
import dev.nocopa.itemcontrol.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

public final class ListMenu extends ControlHolder {

    public static final int SIZE = 54;
    public static final int PER_PAGE = 45;
    public static final int PREVIOUS = 45;
    public static final int PAGE_INFO = 47;
    public static final int UNDO = 48;
    public static final int RESET_ALL = 49;
    public static final int REDO = 50;
    public static final int NEXT = 53;

    private final ItemControlPlugin plugin;
    private final ListMode mode;
    private final List<Material> shown = new ArrayList<>();
    private int page;

    public ListMenu(ItemControlPlugin plugin, ListMode mode, int page) {
        this.plugin = plugin;
        this.mode = mode;
        this.page = page;
        String title = plugin.messages().gui(mode == ListMode.INFO ? "titles.info" : "titles.delete");
        inventory = Bukkit.createInventory(this, SIZE, Text.color(title));
        render();
    }

    public ListMode mode() {
        return mode;
    }

    public int page() {
        return page;
    }

    public void setPage(int page) {
        this.page = page;
    }

    public Material materialAt(int slot) {
        if (slot < 0 || slot >= shown.size()) {
            return null;
        }
        return shown.get(slot);
    }

    public void render() {
        Messages messages = plugin.messages();
        List<Material> all = plugin.registry().list();
        int pages = Math.max(1, (all.size() + PER_PAGE - 1) / PER_PAGE);
        if (page >= pages) {
            page = pages - 1;
        }
        if (page < 0) {
            page = 0;
        }

        inventory.clear();
        shown.clear();
        int start = page * PER_PAGE;
        for (int i = 0; i < PER_PAGE && start + i < all.size(); i++) {
            Material material = all.get(start + i);
            shown.add(material);
            inventory.setItem(i, icon(material));
        }

        ItemStack pane = Items.pane(plugin);
        for (int i = PER_PAGE; i < SIZE; i++) {
            inventory.setItem(i, pane);
        }

        String pageText = messages.gui("lore.page")
                .replace("%page%", String.valueOf(page + 1))
                .replace("%pages%", String.valueOf(pages));
        inventory.setItem(PAGE_INFO, Items.named(Material.PAPER, pageText));

        if (page > 0) {
            inventory.setItem(PREVIOUS, Items.named(Material.ARROW, messages.gui("buttons.previous")));
        }
        if (page < pages - 1) {
            inventory.setItem(NEXT, Items.named(Material.ARROW, messages.gui("buttons.next")));
        }

        if (mode == ListMode.INFO) {
            inventory.setItem(RESET_ALL, Items.named(Material.RED_CONCRETE,
                    messages.gui("buttons.reset-all"), messages.gui("lore.reset-all")));
        } else {
            inventory.setItem(UNDO, Items.named(Material.ORANGE_CONCRETE,
                    messages.gui("buttons.undo"), messages.gui("lore.undo")));
            inventory.setItem(REDO, Items.named(Material.LIGHT_BLUE_CONCRETE,
                    messages.gui("buttons.redo"), messages.gui("lore.redo")));
        }
    }

    private ItemStack icon(Material material) {
        Messages messages = plugin.messages();
        String loreLine = messages.gui(mode == ListMode.DELETE ? "lore.removable" : "lore.listed");
        if (!material.isItem()) {
            return Items.named(Material.BARRIER, "&f" + material.name(), loreLine);
        }
        ItemStack stack = new ItemStack(material);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            List<net.kyori.adventure.text.Component> lore = new ArrayList<>();
            lore.add(Text.color(loreLine));
            meta.lore(lore);
            stack.setItemMeta(meta);
        }
        return stack;
    }
}
