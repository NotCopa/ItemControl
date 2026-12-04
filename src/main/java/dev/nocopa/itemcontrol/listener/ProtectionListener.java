package dev.nocopa.itemcontrol.listener;

import dev.nocopa.itemcontrol.ItemControlPlugin;
import dev.nocopa.itemcontrol.util.Text;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockDispenseEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.ItemSpawnEvent;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.InventoryCreativeEvent;
import org.bukkit.event.inventory.InventoryMoveItemEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.inventory.ItemStack;

public final class ProtectionListener implements Listener {

    private final ItemControlPlugin plugin;

    public ProtectionListener(ItemControlPlugin plugin) {
        this.plugin = plugin;
    }

    private void warn(Player player) {
        player.sendActionBar(Text.color(plugin.messages().raw("blocked")));
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        if (plugin.registry().isBanned(event.getBlockPlaced().getType())
                || plugin.registry().isBanned(event.getItemInHand())) {
            event.setCancelled(true);
            warn(event.getPlayer());
            plugin.scrubLater(event.getPlayer());
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        if (plugin.registry().isBanned(event.getItem())) {
            event.setCancelled(true);
            warn(event.getPlayer());
            plugin.scrubLater(event.getPlayer());
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent event) {
        if (plugin.registry().isBanned(event.getItem().getItemStack())) {
            event.setCancelled(true);
            event.getItem().remove();
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent event) {
        if (plugin.registry().isBanned(event.getItemDrop().getItemStack())) {
            event.getItemDrop().remove();
            plugin.scrubLater(event.getPlayer());
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onItemSpawn(ItemSpawnEvent event) {
        if (plugin.registry().isBanned(event.getEntity().getItemStack())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onOpen(InventoryOpenEvent event) {
        if (event.getPlayer() instanceof Player player) {
            plugin.scrubLater(player);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onCreative(InventoryCreativeEvent event) {
        if (plugin.registry().isBanned(event.getCursor())) {
            event.setCancelled(true);
            if (event.getWhoClicked() instanceof Player player) {
                warn(player);
                plugin.scrubLater(player);
            }
        }
    }

    @EventHandler
    public void onPrepareCraft(PrepareItemCraftEvent event) {
        ItemStack result = event.getInventory().getResult();
        if (plugin.registry().isBanned(result)) {
            event.getInventory().setResult(null);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onCraft(CraftItemEvent event) {
        if (plugin.registry().isBanned(event.getRecipe().getResult())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onHopper(InventoryMoveItemEvent event) {
        if (plugin.registry().isBanned(event.getItem())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onDispense(BlockDispenseEvent event) {
        if (plugin.registry().isBanned(event.getItem())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        plugin.scrubLater(event.getPlayer());
    }

    @EventHandler
    public void onChunkLoad(ChunkLoadEvent event) {
        if (plugin.registry().isEmpty() || !plugin.getConfig().getBoolean("settings.scan-chunk-load", true)) {
            return;
        }
        plugin.purger().enqueue(event.getChunk());
    }
}
