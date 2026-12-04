package dev.nocopa.itemcontrol.util;

import dev.nocopa.itemcontrol.ItemControlPlugin;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

public final class Items {

    private Items() {
    }

    public static ItemStack named(Material material, String name, String... lore) {
        ItemStack stack = new ItemStack(material);
        ItemMeta meta = stack.getItemMeta();
        if (meta == null) {
            return stack;
        }
        meta.displayName(Text.color(name));
        List<Component> lines = new ArrayList<>();
        for (String line : lore) {
            if (line != null && !line.isEmpty()) {
                lines.add(Text.color(line));
            }
        }
        if (!lines.isEmpty()) {
            meta.lore(lines);
        }
        stack.setItemMeta(meta);
        return stack;
    }

    public static ItemStack pane(ItemControlPlugin plugin) {
        Material material = Material.matchMaterial(plugin.getConfig().getString("gui.border-material", "GRAY_STAINED_GLASS_PANE"));
        if (material == null || !material.isItem()) {
            material = Material.GRAY_STAINED_GLASS_PANE;
        }
        return named(material, " ");
    }
}
