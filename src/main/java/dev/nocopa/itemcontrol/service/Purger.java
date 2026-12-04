package dev.nocopa.itemcontrol.service;

import dev.nocopa.itemcontrol.ItemControlPlugin;
import dev.nocopa.itemcontrol.gui.ControlHolder;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.ChunkSnapshot;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.Container;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.ItemFrame;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BlockStateMeta;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;

public final class Purger {

    private record ChunkKey(UUID world, int x, int z) {
    }

    private record BlockPos(UUID world, int x, int y, int z) {
    }

    private record ScanResult(UUID world, List<int[]> positions) {
    }

    private static final int BLOCK_BACKLOG = 150_000;

    private static final EquipmentSlot[] SLOTS = {
            EquipmentSlot.HAND, EquipmentSlot.OFF_HAND, EquipmentSlot.HEAD,
            EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    private final ItemControlPlugin plugin;
    private final Queue<ChunkKey> chunks = new ArrayDeque<>();
    private final Set<ChunkKey> queued = new HashSet<>();
    private final Deque<BlockPos> blocks = new ArrayDeque<>();
    private final Queue<ScanResult> results = new ConcurrentLinkedQueue<>();
    private final AtomicInteger pending = new AtomicInteger();
    private BukkitTask task;

    public Purger(ItemControlPlugin plugin) {
        this.plugin = plugin;
    }

    public void purgeEverything() {
        EnumSet<Material> materials = plugin.registry().snapshot();
        if (materials.isEmpty()) {
            return;
        }
        for (Player player : Bukkit.getOnlinePlayers()) {
            cleanPlayer(player, materials);
        }
        for (World world : Bukkit.getWorlds()) {
            for (Chunk chunk : world.getLoadedChunks()) {
                enqueue(chunk);
            }
        }
    }

    public void enqueue(Chunk chunk) {
        ChunkKey key = new ChunkKey(chunk.getWorld().getUID(), chunk.getX(), chunk.getZ());
        if (queued.add(key)) {
            chunks.add(key);
        }
        start();
    }

    public void scrubPlayer(Player player) {
        EnumSet<Material> materials = plugin.registry().snapshot();
        if (!materials.isEmpty()) {
            cleanPlayer(player, materials);
        }
    }

    public void shutdown() {
        stop();
        chunks.clear();
        queued.clear();
        blocks.clear();
        results.clear();
    }

    private void start() {
        if (task == null) {
            task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 1L, 1L);
        }
    }

    private void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
    }

    private void tick() {
        EnumSet<Material> materials = plugin.registry().snapshot();
        if (materials.isEmpty()) {
            chunks.clear();
            queued.clear();
            blocks.clear();
            results.clear();
            stop();
            return;
        }

        int chunkBudget = Math.max(1, plugin.getConfig().getInt("settings.chunks-per-tick", 2));
        while (chunkBudget-- > 0 && !chunks.isEmpty() && blocks.size() < BLOCK_BACKLOG) {
            ChunkKey key = chunks.poll();
            queued.remove(key);
            World world = Bukkit.getWorld(key.world());
            if (world == null || !world.isChunkLoaded(key.x(), key.z())) {
                continue;
            }
            Chunk chunk = world.getChunkAt(key.x(), key.z());
            cleanChunkContents(chunk, materials);
            ChunkSnapshot snapshot = chunk.getChunkSnapshot(false, false, false);
            UUID worldId = world.getUID();
            int minY = world.getMinHeight();
            int maxY = world.getMaxHeight();
            EnumSet<Material> copy = EnumSet.copyOf(materials);
            pending.incrementAndGet();
            Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> scan(worldId, snapshot, minY, maxY, copy));
        }

        ScanResult result;
        while ((result = results.poll()) != null) {
            for (int[] position : result.positions()) {
                blocks.add(new BlockPos(result.world(), position[0], position[1], position[2]));
            }
        }

        int blockBudget = Math.max(1, plugin.getConfig().getInt("settings.blocks-per-tick", 1000));
        while (blockBudget-- > 0 && !blocks.isEmpty()) {
            BlockPos pos = blocks.poll();
            World world = Bukkit.getWorld(pos.world());
            if (world == null || !world.isChunkLoaded(pos.x() >> 4, pos.z() >> 4)) {
                continue;
            }
            Block block = world.getBlockAt(pos.x(), pos.y(), pos.z());
            if (materials.contains(block.getType())) {
                removeBlock(block, materials);
            }
        }

        if (chunks.isEmpty() && blocks.isEmpty() && results.isEmpty() && pending.get() == 0) {
            stop();
        }
    }

    private void scan(UUID worldId, ChunkSnapshot snapshot, int minY, int maxY, Set<Material> materials) {
        List<int[]> found = new ArrayList<>();
        try {
            int baseX = snapshot.getX() << 4;
            int baseZ = snapshot.getZ() << 4;
            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 16; z++) {
                    for (int y = minY; y < maxY; y++) {
                        if (materials.contains(snapshot.getBlockType(x, y, z))) {
                            found.add(new int[]{baseX + x, y, baseZ + z});
                        }
                    }
                }
            }
        } finally {
            results.add(new ScanResult(worldId, found));
            pending.decrementAndGet();
        }
    }

    private void removeBlock(Block block, Set<Material> materials) {
        if (plugin.getConfig().getBoolean("settings.drop-container-contents", true)) {
            BlockState state = block.getState(false);
            if (state instanceof Container container) {
                Inventory inventory = container.getInventory();
                for (ItemStack stack : inventory.getContents()) {
                    if (stack != null && !stack.getType().isAir() && !materials.contains(stack.getType())) {
                        block.getWorld().dropItemNaturally(block.getLocation(), stack);
                    }
                }
                inventory.clear();
            }
        }
        block.setType(Material.AIR, false);
    }

    private void cleanChunkContents(Chunk chunk, Set<Material> materials) {
        if (plugin.getConfig().getBoolean("settings.clean-containers", true)) {
            for (BlockState state : chunk.getTileEntities(false)) {
                if (state instanceof Container container) {
                    cleanInventory(container.getInventory(), materials);
                }
            }
        }
        for (Entity entity : chunk.getEntities()) {
            try {
                cleanEntity(entity, materials);
            } catch (RuntimeException ignored) {
            }
        }
    }

    private void cleanEntity(Entity entity, Set<Material> materials) {
        if (entity instanceof Player) {
            return;
        }
        if (entity instanceof Item item) {
            if (materials.contains(item.getItemStack().getType())) {
                item.remove();
            }
            return;
        }
        if (entity instanceof ItemFrame frame) {
            if (plugin.getConfig().getBoolean("settings.clean-item-frames", true)
                    && materials.contains(frame.getItem().getType())) {
                frame.setItem(null);
            }
            return;
        }
        if (entity instanceof InventoryHolder holder && plugin.getConfig().getBoolean("settings.clean-containers", true)) {
            cleanInventory(holder.getInventory(), materials);
        }
        if (entity instanceof LivingEntity living) {
            EntityEquipment equipment = living.getEquipment();
            if (equipment != null) {
                for (EquipmentSlot slot : SLOTS) {
                    if (materials.contains(equipment.getItem(slot).getType())) {
                        equipment.setItem(slot, null);
                    }
                }
            }
        }
    }

    private void cleanPlayer(Player player, Set<Material> materials) {
        boolean changed = cleanInventory(player.getInventory(), materials);
        if (plugin.getConfig().getBoolean("settings.clean-ender-chests", true)) {
            changed |= cleanInventory(player.getEnderChest(), materials);
        }
        ItemStack cursor = player.getItemOnCursor();
        if (materials.contains(cursor.getType())) {
            player.setItemOnCursor(null);
            changed = true;
        }
        Inventory top = player.getOpenInventory().getTopInventory();
        InventoryType type = top.getType();
        if (!(top.getHolder() instanceof ControlHolder)
                && type != InventoryType.CRAFTING
                && type != InventoryType.CREATIVE
                && type != InventoryType.PLAYER) {
            changed |= cleanInventory(top, materials);
        }
        if (changed) {
            player.updateInventory();
        }
    }

    private static boolean cleanInventory(Inventory inventory, Set<Material> materials) {
        boolean changed = false;
        ItemStack[] contents = inventory.getContents();
        for (int i = 0; i < contents.length; i++) {
            ItemStack stack = contents[i];
            if (stack == null || stack.getType().isAir()) {
                continue;
            }
            if (materials.contains(stack.getType())) {
                inventory.setItem(i, null);
                changed = true;
            } else if (stripNested(stack, materials)) {
                inventory.setItem(i, stack);
                changed = true;
            }
        }
        return changed;
    }

    private static boolean stripNested(ItemStack stack, Set<Material> materials) {
        if (!(stack.getItemMeta() instanceof BlockStateMeta meta)) {
            return false;
        }
        BlockState state = meta.getBlockState();
        if (!(state instanceof Container container)) {
            return false;
        }
        Inventory inner = container.getSnapshotInventory();
        boolean changed = false;
        ItemStack[] contents = inner.getContents();
        for (int i = 0; i < contents.length; i++) {
            ItemStack content = contents[i];
            if (content != null && materials.contains(content.getType())) {
                inner.setItem(i, null);
                changed = true;
            }
        }
        if (changed) {
            meta.setBlockState(container);
            stack.setItemMeta(meta);
        }
        return changed;
    }
}
