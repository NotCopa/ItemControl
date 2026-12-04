package dev.nocopa.itemcontrol;

import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import dev.nocopa.itemcontrol.command.ItemControlCommand;
import dev.nocopa.itemcontrol.gui.MenuListener;
import dev.nocopa.itemcontrol.gui.MenuService;
import dev.nocopa.itemcontrol.listener.ProtectionListener;
import dev.nocopa.itemcontrol.service.ActionLog;
import dev.nocopa.itemcontrol.service.ItemRegistry;
import dev.nocopa.itemcontrol.service.Messages;
import dev.nocopa.itemcontrol.service.Purger;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;

public final class ItemControlPlugin extends JavaPlugin {

    private Messages messages;
    private ItemRegistry registry;
    private ActionLog actionLog;
    private Purger purger;
    private MenuService menus;
    private BukkitTask scanTask;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        if (!new File(getDataFolder(), "delete-blocks.yml").exists()) {
            saveResource("delete-blocks.yml", false);
        }

        messages = new Messages(this);
        registry = new ItemRegistry(this);
        registry.load();
        actionLog = new ActionLog(this);
        purger = new Purger(this);
        menus = new MenuService(this);

        Bukkit.getPluginManager().registerEvents(new MenuListener(this), this);
        Bukkit.getPluginManager().registerEvents(new ProtectionListener(this), this);

        ItemControlCommand command = new ItemControlCommand(this);
        getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS,
                event -> event.registrar().register(command.build()));

        restartScanTask();
        Bukkit.getScheduler().runTaskLater(this, purger::purgeEverything, 40L);
    }

    @Override
    public void onDisable() {
        if (menus != null) {
            menus.shutdown();
        }
        if (purger != null) {
            purger.shutdown();
        }
        Bukkit.getScheduler().cancelTasks(this);
    }

    public void reloadAll() {
        reloadConfig();
        registry.load();
        restartScanTask();
        purger.purgeEverything();
    }

    public void scrubLater(Player player) {
        if (registry.isEmpty()) {
            return;
        }
        Bukkit.getScheduler().runTask(this, () -> {
            if (player.isOnline()) {
                purger.scrubPlayer(player);
            }
        });
    }

    private void restartScanTask() {
        if (scanTask != null) {
            scanTask.cancel();
            scanTask = null;
        }
        long ticks = getConfig().getLong("settings.inventory-scan-ticks", 100L);
        if (ticks <= 0) {
            return;
        }
        scanTask = Bukkit.getScheduler().runTaskTimer(this, () -> {
            if (registry.isEmpty()) {
                return;
            }
            for (Player player : Bukkit.getOnlinePlayers()) {
                purger.scrubPlayer(player);
            }
        }, ticks, ticks);
    }

    public Messages messages() {
        return messages;
    }

    public ItemRegistry registry() {
        return registry;
    }

    public ActionLog actionLog() {
        return actionLog;
    }

    public Purger purger() {
        return purger;
    }

    public MenuService menus() {
        return menus;
    }
}
