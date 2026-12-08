package fr.ign.voxatile.modules.luanti;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Collection;

import org.apache.commons.io.IOUtils;

import fr.ign.voxatile.core.generation.SquareUnitsTileGenerator;
import fr.ign.voxatile.core.utils.FileHelpers;
import fr.ign.voxatile.core.utils.world2d.WorldBBox2d;
import fr.ign.voxatile.core.utils.world3d.WorldBBox3d;
import fr.ign.voxatile.core.utils.world3d.WorldCoords3d;
import fr.ign.voxatile.core.world.MapWriteException;
import fr.ign.voxatile.core.world.VoxelWorld;
import fr.ign.voxatile.core.world.VoxelWorldMetadata;
import fr.ign.voxatile.modules.luanti.utils.SQLiteMapWriter;

/**
 * Implementation of {@link VoxelWorld} that creates a playable world specifically for Luanti.
 */
public class LuantiVoxelWorld extends VoxelWorld {
    // See MAX_MAP_GENERATION_LIMIT constant on Luanti
    // https://github.com/luanti-org/luanti/blob/master/src/constants.h#L69
    private static final WorldBBox3d MAX_LIMIT = new WorldBBox3d(
        new WorldCoords3d(-31_007, -31_007, -31_007),
        new WorldCoords3d(31_007, 31_007, 31_007)
    );

    private final File destination;
    private SQLiteMapWriter mapWriter;

    /**
     * Constructs a new {@code LuantiVoxelWorld}.
     * The limits of the world have to be set using {@link #setLimits(WorldBBox3d)}
     *
     * @param destination Directory where to save data to. If null nothing is saved.
     */
    public LuantiVoxelWorld(File destination) {
        super(new VoxelWorldMetadata());
        this.destination = destination;
    }

    private void CreateWorldDirectory(String target) throws MapWriteException {
        File targetFile = new File(destination, target);
        try {
            Files.createDirectories(targetFile.toPath());
        } catch (IOException e) {
            throw new MapWriteException("Could not create directory %s".formatted(targetFile), e);
        }
    }

    private void ResourceToWorld(String source, String target) throws MapWriteException {
        File targetFile = new File(destination, target);
        InputStream inputStream =  this.getClass().getResourceAsStream(source);
        try {
            java.nio.file.Files.copy(inputStream, targetFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new MapWriteException("Could not write file %s".formatted(targetFile), e);
        }
        IOUtils.closeQuietly(inputStream);        
    }

    @Override
    public WorldBBox3d maxLimits() {
        return MAX_LIMIT;
    }

    @Override
    public LuantiVoxelTile newTile(WorldBBox3d limits) {
        return new LuantiVoxelTile(mapWriter, limits);
    }

    @Override
    public void initialize() throws MapWriteException {
        if (destination == null)
            return;

        if (!destination.exists() || !destination.isDirectory())
            throw new MapWriteException("Directory %s can not be accessed".formatted(destination));

        mapWriter = new SQLiteMapWriter(new File(destination, "map.sqlite"));
        mapWriter.createDatabase();
    }

    /**
     * {@inheritDoc}
     * The world is exported in a format for Luanti.
     */
    @Override
    public void finalizeAndSave() throws MapWriteException {
        if (destination == null)
            return; // Save disabled if null destination

        try {
            mapWriter.close();

            FileHelpers.write(new File(destination, "world.mt"), """
                world_name = %s
                enable_damage = true
                creative_mode = true
                auth_backend = sqlite3
                player_backend = sqlite3
                gameid = minetest
                """.formatted(metadata.getWorldName()));
            FileHelpers.write(new File(destination, "map_meta.txt"), """
                mapgen_limit = 31000
                mg_name = singlenode
                seed = 0
                [end_of_params]
                """);

            FileHelpers.write(new File(destination, "voxatile.json"), metadata.toJson());
        } catch (Exception e) {
            throw new MapWriteException(e);
        }

        CreateWorldDirectory("worldmods/voxatile");
        ResourceToWorld("mods/voxatile/mod.conf","worldmods/voxatile/mod.conf");
        ResourceToWorld("mods/voxatile/init.lua","worldmods/voxatile/init.lua");
//            ResourceToWorld("mods/voxatile/README.md","worldmods/voxatile/README.md");
//            ResourceToWorld("mods/voxatile/LICENSE.txt","worldmods/voxatile/LICENSE.txt");

    }

    @Override
    public Collection<WorldBBox2d> tiles(int maxTileSize) {
        SquareUnitsTileGenerator tileGenerator = new SquareUnitsTileGenerator(Block.SIZE, limits().to2d());
        return tileGenerator.getTiles(maxTileSize);
    }
}
