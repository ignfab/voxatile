package fr.ign.voxatile.modules.luanti;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMaps;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;

import fr.ign.voxatile.core.placeables.Placeable;
import fr.ign.voxatile.core.utils.ActivityWatcher;
import fr.ign.voxatile.core.utils.world3d.WorldBBox3d;
import fr.ign.voxatile.core.world.MapWriteException;
import fr.ign.voxatile.core.world.VoxelTile;
import fr.ign.voxatile.modules.luanti.utils.SQLiteMapWriter;

/**
 * Implementation of {@link VoxelTile} for Luanti.
 */
public class LuantiVoxelTile extends VoxelTile {

    private final SQLiteMapWriter mapWriter;

    private final Long2ObjectMap<Block> blocks = Long2ObjectMaps.synchronize(new Long2ObjectOpenHashMap<>());

    /**
     * Creates a new {@code LuantiVoxelTile}.
     *
     * @param mapWriter SQLite writer for map blocks
     * @param limits Limits of this tile (must be contained in world limits)
     */
    public LuantiVoxelTile(SQLiteMapWriter mapWriter, WorldBBox3d limits) {
        super(limits);
        this.mapWriter = mapWriter;
    }

    // Retrieves or creates the mapblock corresponding to given voxel position.
    private Block getOrCreateBlock(int blockX, int blockY, int blockZ) {
        return blocks.computeIfAbsent(coordsToPos(blockX, blockY, blockZ), k -> new Block());
    }

    private Block getBlock(int blockX, int blockY, int blockZ) {
        return blocks.get(coordsToPos(blockX, blockY, blockZ));
    }

    private long coordsToPos(int blockX, int blockY, int blockZ) {
        // See position hashing algorithm on world format documentation
        // https://github.com/luanti-org/luanti/blob/master/doc/world_format.md#position-hashing
        return blockZ * 16777216L + blockY * 4096L + blockX;
    }

    /**
     * Places the voxel into this world tile at the specified coordinates.
     * The specified coordinates must be in the coordinate system used by Luanti.
     *
     * @param x the x-coordinate value
     * @param y the y-coordinate value
     * @param z the z-coordinate value
     * @param voxel the voxel to place
     */
    protected void set(int x, int y, int z, LuantiVoxel voxel) {
        // (In-Game coords to world coords) XZY => XYZ
        if (!limits().contains(x, z, y)) return;

        getOrCreateBlock(x >> 4, y >> 4, z >> 4).set(x & 0x0f, y & 0x0f, z & 0x0f, voxel);

        // (In-Game coords to world coords) XZY => XYZ
        updateHeightmaps(x, z, y);
    }

    /**
     * {@inheritDoc}
     * This tile is exported in a format for Luanti.
     */
    @Override
    public void save() throws MapWriteException {
        if (mapWriter == null)
            return; // Save disabled if null writer

        AtomicInteger savedBlocks = new AtomicInteger(0);
        try (ActivityWatcher watcher = new ActivityWatcher(
            Duration.ofSeconds(3),
            Duration.ofSeconds(3),
            () -> {
                int saved = savedBlocks.get();
                int total = blocks.size();
                return "%d/%d mapblocks saved (%d%%)".formatted(saved, total, 100 * saved / total);
            }
        )) {
            watcher.start();
            for (Long2ObjectMap.Entry<Block> entry : Long2ObjectMaps.fastIterable(blocks)) {
                mapWriter.insertBlock(entry.getLongKey(), entry.getValue());
                savedBlocks.incrementAndGet();
            }
            watcher.stop();
        }
    }

    /**
     * {@inheritDoc}
     * The returned voxel is not necessarily one placed using {@link Placeable#place}.
     * It may be an air node created when the world is initialized.
     * <p>
     * If you try to get a voxel outside the tile limits, it will return {@link LuantiVoxel#DEFAULT_VOXEL}.
     */
    @Override
    public Placeable getVoxel(int x, int y, int z) {
        // X/Y/Z => X/Z/Y
        Block block = getBlock(x >> 4, z >> 4, y >> 4);

        if (block == null) return LuantiVoxel.DEFAULT_VOXEL;

        // X/Y/Z => X/Z/Y
        return block.get(x & 0x0f, z & 0x0f, y & 0x0f);
    }
}
