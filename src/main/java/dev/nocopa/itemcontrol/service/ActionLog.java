package dev.nocopa.itemcontrol.service;

import dev.nocopa.itemcontrol.ItemControlPlugin;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public final class ActionLog {

    private final ItemControlPlugin plugin;
    private final File file;

    public ActionLog(ItemControlPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "log.txt");
        try {
            plugin.getDataFolder().mkdirs();
            file.createNewFile();
        } catch (IOException ex) {
            plugin.getLogger().warning("Could not create log.txt: " + ex.getMessage());
        }
    }

    public synchronized void write(String actor, String action, String details) {
        if (!plugin.getConfig().getBoolean("settings.log-actions", true)) {
            return;
        }
        String line = "[" + timestamp() + "] " + actor + " | " + action
                + (details == null || details.isEmpty() ? "" : " | " + details)
                + System.lineSeparator();
        try {
            Files.writeString(file.toPath(), line, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException ex) {
            plugin.getLogger().warning("Could not write to log.txt: " + ex.getMessage());
        }
    }

    private String timestamp() {
        String pattern = plugin.getConfig().getString("settings.date-format", "yyyy-MM-dd HH:mm:ss");
        DateTimeFormatter formatter;
        try {
            formatter = DateTimeFormatter.ofPattern(pattern);
        } catch (IllegalArgumentException ex) {
            formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        }
        return LocalDateTime.now().format(formatter);
    }
}
