package fr.ign.voxatile.modules.luanti;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Collection;

import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.ObjectWriter;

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

    private static final ObjectWriter JSON_WRITER = new ObjectMapper().writer().withDefaultPrettyPrinter();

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

    private void createDirectory(String target) throws MapWriteException {
        try {
            Files.createDirectories(Paths.get(target));
        } catch (IOException e) {
            throw new MapWriteException("Could not create directory %s".formatted(target), e);
        }
    }

    private void copyResourceToWorld(String source, String target) throws MapWriteException {
        File targetFile = new File(destination, target);

        createDirectory(targetFile.getParent());

        try (InputStream stream = this.getClass().getClassLoader().getResourceAsStream(source)) {
            Files.copy(stream, targetFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new MapWriteException("Could not write file %s".formatted(targetFile), e);
        }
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

    @Override
    public void finalizeAndSave() throws MapWriteException {
        if (destination == null)
            return; // Save disabled if null destination

        try {
            // Write map database
            mapWriter.close();

            // Write world.mt file
            FileHelpers.write(new File(destination, "world.mt"), """
                world_name = %s
                gameid = minetest
                backend = sqlite3
                auth_backend = sqlite3
                player_backend = sqlite3
                mod_storage_backend = sqlite3
                """.formatted(metadata.getWorldName()));

            // Write voxatile.json file
            FileHelpers.write(new File(destination, "voxatile.json"), JSON_WRITER.writeValueAsString(metadata));
        } catch (Exception e) {
            throw new MapWriteException(e);
        }

        copyResourceToWorld("modules/luanti/map_meta.txt", "map_meta.txt");

        // Install Voxatile mod
        copyResourceToWorld("modules/luanti/mods/voxatile/mod.conf", "worldmods/voxatile/mod.conf");
        copyResourceToWorld("modules/luanti/mods/voxatile/init.lua", "worldmods/voxatile/init.lua");
        copyResourceToWorld("modules/luanti/mods/voxatile/README.md", "worldmods/voxatile/README.md");
        copyResourceToWorld("modules/luanti/mods/voxatile/LICENSE.txt", "worldmods/voxatile/LICENSE.txt");
    }

    @Override
    public Collection<WorldBBox2d> tiles(int maxTileSize) {
        SquareUnitsTileGenerator tileGenerator = new SquareUnitsTileGenerator(Block.SIZE, limits().to2d());
        return tileGenerator.getTiles(maxTileSize);
    }
}
