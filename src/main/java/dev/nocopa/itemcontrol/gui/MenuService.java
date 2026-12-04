package dev.nocopa.itemcontrol.gui;

import dev.nocopa.itemcontrol.ItemControlPlugin;
import dev.nocopa.itemcontrol.service.Messages;
import dev.nocopa.itemcontrol.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class MenuService {

    private static final class Session {
        private final ItemStack[] stage = new ItemStack[AddMenu.INNER.length];
        private boolean transition;

        private boolean isEmpty() {
            for (ItemStack stack : stage) {
                if (stack != null) {
                    return false;
                }
            }
            return true;
        }
    }

    private final ItemControlPlugin plugin;
    private final Map<UUID, Session> sessions = new HashMap<>();

    public MenuService(ItemControlPlugin plugin) {
        this.plugin = plugin;
    }

    private Session session(Player player) {
        return sessions.computeIfAbsent(player.getUniqueId(), id -> new Session());
    }

    private void later(Player player, Runnable action) {
        Session session = session(player);
        session.transition = true;
        Bukkit.getScheduler().runTask(plugin, () -> {
            try {
                if (player.isOnline()) {
                    action.run();
                }
            } finally {
                session.transition = false;
            }
        });
    }

    public void openAdd(Player player) {
        Session session = session(player);
        AddMenu menu = new AddMenu(plugin, session.stage);
        Arrays.fill(session.stage, null);
        player.openInventory(menu.getInventory());
    }

    public void openInfo(Player player) {
        player.openInventory(new ListMenu(plugin, ListMode.INFO, 0).getInventory());
    }

    public void openDelete(Player player) {
        player.openInventory(new ListMenu(plugin, ListMode.DELETE, 0).getInventory());
    }

    private void openConfirm(Player player, ConfirmAction action) {
        int count = action == ConfirmAction.CONFIRM_STAGE ? stageMaterials(session(player)).size() : 0;
        player.openInventory(new ConfirmMenu(plugin, action, count).getInventory());
    }

    private Set<Material> stageMaterials(Session session) {
        Set<Material> materials = EnumSet.noneOf(Material.class);
        for (ItemStack stack : session.stage) {
            if (stack != null) {
                materials.add(stack.getType());
            }
        }
        return materials;
    }

    private void stash(Session session, Inventory inventory) {
        ItemStack[] drained = AddMenu.drain(inventory);
        System.arraycopy(drained, 0, session.stage, 0, drained.length);
    }

    private void give(Player player, ItemStack stack) {
        Map<Integer, ItemStack> leftover = player.getInventory().addItem(stack);
        for (ItemStack rest : leftover.values()) {
            player.getWorld().dropItemNaturally(player.getLocation(), rest);
        }
    }

    public void returnStage(Player player) {
        Session session = sessions.get(player.getUniqueId());
        if (session == null) {
            return;
        }
        for (int i = 0; i < session.stage.length; i++) {
            if (session.stage[i] != null) {
                give(player, session.stage[i]);
                session.stage[i] = null;
            }
        }
    }

    public void returnInventory(Player player, Inventory inventory) {
        for (ItemStack stack : AddMenu.drain(inventory)) {
            if (stack != null) {
                give(player, stack);
            }
        }
    }

    public void handleClose(Player player, ControlHolder holder, Inventory inventory) {
        Session session = session(player);
        if (session.transition) {
            return;
        }
        if (holder instanceof AddMenu) {
            returnInventory(player, inventory);
        } else if (holder instanceof ConfirmMenu) {
            returnStage(player);
        }
    }

    public void handleQuit(Player player) {
        Inventory top = player.getOpenInventory().getTopInventory();
        if (top.getHolder() instanceof AddMenu) {
            returnInventory(player, top);
        }
        returnStage(player);
        sessions.remove(player.getUniqueId());
    }

    public void shutdown() {
        for (Session session : sessions.values()) {
            session.transition = false;
        }
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.getOpenInventory().getTopInventory().getHolder() instanceof ControlHolder) {
                player.closeInventory();
            }
            returnStage(player);
        }
        sessions.clear();
    }

    public void requestReset(Player player, Inventory inventory) {
        Session session = session(player);
        stash(session, inventory);
        if (session.isEmpty()) {
            plugin.messages().send(player, "nothing-to-reset");
            return;
        }
        later(player, () -> openConfirm(player, ConfirmAction.RESET_STAGE));
    }

    public void requestConfirm(Player player, Inventory inventory) {
        Session session = session(player);
        stash(session, inventory);
        if (session.isEmpty()) {
            plugin.messages().send(player, "place-items-first");
            return;
        }
        later(player, () -> openConfirm(player, ConfirmAction.CONFIRM_STAGE));
    }

    public void requestResetAll(Player player) {
        if (plugin.registry().isEmpty()) {
            plugin.messages().send(player, "nothing-to-reset-all");
            return;
        }
        later(player, () -> openConfirm(player, ConfirmAction.RESET_ALL));
    }

    public void confirmYes(Player player, ConfirmAction action) {
        Session session = session(player);
        switch (action) {
            case RESET_STAGE -> {
                returnStage(player);
                plugin.actionLog().write(player.getName(), "reset-placed-items", "");
                plugin.messages().send(player, "reset-done");
                later(player, () -> openAdd(player));
            }
            case CONFIRM_STAGE -> {
                Set<Material> materials = stageMaterials(session);
                Arrays.fill(session.stage, null);
                later(player, player::closeInventory);
                startCountdown(player, materials);
            }
            case RESET_ALL -> {
                List<Material> previous = plugin.registry().clearAll();
                plugin.actionLog().write(player.getName(), "reset-deleted-list", join(previous));
                plugin.messages().send(player, "all-reset");
                later(player, () -> openInfo(player));
            }
        }
    }

    public void confirmNo(Player player, ConfirmAction action) {
        if (action == ConfirmAction.RESET_ALL) {
            later(player, () -> openInfo(player));
        } else {
            later(player, () -> openAdd(player));
        }
    }

    private void startCountdown(Player player, Set<Material> materials) {
        UUID id = player.getUniqueId();
        String name = player.getName();
        int seconds = Math.max(0, plugin.getConfig().getInt("settings.countdown-seconds", 3));
        new BukkitRunnable() {
            private int left = seconds;

            @Override
            public void run() {
                if (left > 0) {
                    Player online = Bukkit.getPlayer(id);
                    if (online != null) {
                        String text = plugin.messages().raw("countdown").replace("%seconds%", String.valueOf(left));
                        online.sendActionBar(Text.color(text));
                    }
                    left--;
                    return;
                }
                cancel();
                applyDeletion(id, name, materials);
            }
        }.runTaskTimer(plugin, 0L, 20L);
    }

    private void applyDeletion(UUID id, String name, Set<Material> materials) {
        List<Material> added = plugin.registry().ban(materials);
        Player online = Bukkit.getPlayer(id);
        if (added.isEmpty()) {
            if (online != null) {
                plugin.messages().send(online, "already-deleted");
            }
            return;
        }
        String names = join(added);
        plugin.actionLog().write(name, "delete", names);
        if (online != null) {
            plugin.messages().send(online, "deleted-done", "%items%", names);
        }
        plugin.purger().purgeEverything();
    }

    public void removeFromList(Player player, ListMenu menu, int slot) {
        Material material = menu.materialAt(slot);
        if (material == null) {
            return;
        }
        if (plugin.registry().removeFromList(material)) {
            plugin.actionLog().write(player.getName(), "remove-from-list", material.name());
            plugin.messages().send(player, "removed-from-list", "%item%", material.name());
        }
        menu.render();
    }

    public void undo(Player player, ListMenu menu) {
        Material material = plugin.registry().undo();
        if (material == null) {
            plugin.messages().send(player, "nothing-to-undo");
            return;
        }
        plugin.purger().purgeEverything();
        plugin.actionLog().write(player.getName(), "undo", material.name());
        plugin.messages().send(player, "undo-done", "%item%", material.name());
        menu.render();
    }

    public void redo(Player player, ListMenu menu) {
        Material material = plugin.registry().redo();
        if (material == null) {
            plugin.messages().send(player, "nothing-to-redo");
            return;
        }
        plugin.actionLog().write(player.getName(), "redo", material.name());
        plugin.messages().send(player, "redo-done", "%item%", material.name());
        menu.render();
    }

    private String join(List<Material> materials) {
        return String.join(", ", materials.stream().map(Material::name).toList());
    }

    public Messages messages() {
        return plugin.messages();
    }
}
