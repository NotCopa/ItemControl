package dev.nocopa.itemcontrol.gui;

import dev.nocopa.itemcontrol.ItemControlPlugin;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;

public final class MenuListener implements Listener {

    private final ItemControlPlugin plugin;
    private final MenuService menus;

    public MenuListener(ItemControlPlugin plugin) {
        this.plugin = plugin;
        this.menus = plugin.menus();
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        Inventory top = event.getInventory();
        if (!(top.getHolder() instanceof ControlHolder holder)) {
            return;
        }
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        int raw = event.getRawSlot();
        boolean inTop = raw >= 0 && raw < top.getSize();

        if (holder instanceof AddMenu) {
            handleAdd(event, player, top, inTop, raw);
            return;
        }

        event.setCancelled(true);
        if (!inTop) {
            return;
        }
        ClickType click = event.getClick();
        if (holder instanceof ConfirmMenu confirm) {
            if (!(click.isLeftClick() || click.isRightClick())) {
                return;
            }
            if (raw == ConfirmMenu.YES) {
                menus.confirmYes(player, confirm.action());
            } else if (raw == ConfirmMenu.NO) {
                menus.confirmNo(player, confirm.action());
            }
        } else if (holder instanceof ListMenu list) {
            handleList(click, player, list, raw);
        }
    }

    private void handleAdd(InventoryClickEvent event, Player player, Inventory top, boolean inTop, int raw) {
        if (event.getAction() == InventoryAction.COLLECT_TO_CURSOR) {
            event.setCancelled(true);
            return;
        }
        if (!inTop || AddMenu.isInner(raw)) {
            return;
        }
        event.setCancelled(true);
        ClickType click = event.getClick();
        if (!(click.isLeftClick() || click.isRightClick())) {
            return;
        }
        if (raw == AddMenu.RESET) {
            menus.requestReset(player, top);
        } else if (raw == AddMenu.CONFIRM) {
            menus.requestConfirm(player, top);
        }
    }

    private void handleList(ClickType click, Player player, ListMenu list, int raw) {
        if (raw < ListMenu.PER_PAGE) {
            boolean dropKey = click == ClickType.DROP || click == ClickType.CONTROL_DROP;
            if (list.mode() == ListMode.DELETE && dropKey) {
                menus.removeFromList(player, list, raw);
            }
            return;
        }
        if (!(click.isLeftClick() || click.isRightClick())) {
            return;
        }
        if (raw == ListMenu.PREVIOUS) {
            list.setPage(list.page() - 1);
            list.render();
        } else if (raw == ListMenu.NEXT) {
            list.setPage(list.page() + 1);
            list.render();
        } else if (list.mode() == ListMode.INFO && raw == ListMenu.RESET_ALL) {
            menus.requestResetAll(player);
        } else if (list.mode() == ListMode.DELETE && raw == ListMenu.UNDO) {
            menus.undo(player, list);
        } else if (list.mode() == ListMode.DELETE && raw == ListMenu.REDO) {
            menus.redo(player, list);
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        Inventory top = event.getInventory();
        if (!(top.getHolder() instanceof ControlHolder holder)) {
            return;
        }
        if (holder instanceof AddMenu) {
            for (int raw : event.getRawSlots()) {
                if (raw < top.getSize() && !AddMenu.isInner(raw)) {
                    event.setCancelled(true);
                    return;
                }
            }
        } else {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        Inventory inventory = event.getInventory();
        if (inventory.getHolder() instanceof ControlHolder holder && event.getPlayer() instanceof Player player) {
            menus.handleClose(player, holder, inventory);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        menus.handleQuit(event.getPlayer());
    }
}
