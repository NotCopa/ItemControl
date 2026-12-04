package dev.nocopa.itemcontrol.service;

import dev.nocopa.itemcontrol.ItemControlPlugin;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;

import java.io.File;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class ItemRegistry {

    private final ItemControlPlugin plugin;
    private final File file;
    private final Set<Material> banned = new LinkedHashSet<>();
    private final Deque<Material> undoStack = new ArrayDeque<>();
    private final Deque<Material> redoStack = new ArrayDeque<>();

    public ItemRegistry(ItemControlPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "delete-blocks.yml");
    }

    public void load() {
        banned.clear();
        undoStack.clear();
        redoStack.clear();
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        for (String name : yaml.getStringList("deleted")) {
            Material material = Material.matchMaterial(name);
            if (material != null && !material.isAir() && (material.isItem() || material.isBlock())) {
                banned.add(material);
            } else {
                plugin.getLogger().warning("Unknown entry in delete-blocks.yml: " + name);
            }
        }
    }

    public void save() {
        YamlConfiguration yaml = new YamlConfiguration();
        List<String> names = new ArrayList<>();
        for (Material material : banned) {
            names.add(material.name());
        }
        yaml.set("deleted", names);
        try {
            yaml.save(file);
        } catch (IOException ex) {
            plugin.getLogger().warning("Could not save delete-blocks.yml: " + ex.getMessage());
        }
    }

    public boolean isEmpty() {
        return banned.isEmpty();
    }

    public boolean isBanned(Material material) {
        return material != null && banned.contains(material);
    }

    public boolean isBanned(ItemStack stack) {
        return stack != null && !banned.isEmpty() && banned.contains(stack.getType());
    }

    public EnumSet<Material> snapshot() {
        EnumSet<Material> copy = EnumSet.noneOf(Material.class);
        copy.addAll(banned);
        return copy;
    }

    public List<Material> list() {
        return new ArrayList<>(banned);
    }

    public List<Material> ban(Collection<Material> materials) {
        List<Material> added = new ArrayList<>();
        for (Material material : materials) {
            if (banned.add(material)) {
                added.add(material);
            }
        }
        if (!added.isEmpty()) {
            save();
        }
        return added;
    }

    public boolean removeFromList(Material material) {
        if (!banned.remove(material)) {
            return false;
        }
        undoStack.push(material);
        redoStack.clear();
        save();
        return true;
    }

    public Material undo() {
        Material material = undoStack.poll();
        if (material == null) {
            return null;
        }
        banned.add(material);
        redoStack.push(material);
        save();
        return material;
    }

    public Material redo() {
        Material material = redoStack.poll();
        if (material == null) {
            return null;
        }
        banned.remove(material);
        undoStack.push(material);
        save();
        return material;
    }

    public List<Material> clearAll() {
        List<Material> previous = new ArrayList<>(banned);
        banned.clear();
        for (Material material : previous) {
            undoStack.push(material);
        }
        redoStack.clear();
        save();
        return previous;
    }
}
