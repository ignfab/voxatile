package fr.ign.voxatile.core.tasks;

import java.util.Optional;

import fr.ign.voxatile.core.generation.GenerationTile;
import fr.ign.voxatile.core.generation.heightmaps.ReadableHeightmap;
import fr.ign.voxatile.core.generation.heightmaps.ReadableHeightmapSpec;
import fr.ign.voxatile.core.models.ModelSelection;
import fr.ign.voxatile.core.models.Shape2dConvertibleModel;
import fr.ign.voxatile.core.models.values.ModelValue;
import fr.ign.voxatile.core.placeables.Structure;
import fr.ign.voxatile.core.placeables.layouts.LayoutBuildersList;
import fr.ign.voxatile.core.utils.world3d.WorldBBox3d;
import fr.ign.voxatile.core.voxelization.shape2d.LineString2d;
import fr.ign.voxatile.core.voxelization.shape2d.iterator.IndexedPosition2d;
import fr.ign.voxatile.core.voxelization.shape2d.voxelizer.ThickLinearIndexedVoxelizer2d;

/**
 * A task rendering lines by placing structure along them.
 */
public class RenderLines2dTask extends ModelTask<Shape2dConvertibleModel> {
    // In layout, X is for linear direction (starting at 0, looping over bbox max x), Y for both orthogonal directions (0 is central axis).
    private final LayoutBuildersList builders;
    private final ReadableHeightmapSpec heightmapSpec;
    private final ModelValue widthValue;

    /**
     * Creates a new {@code RenderLines2dTask}.
     * <p>
     * Layout builder will be used to build a structure that will be drawn along the linestrings.
     * <p>
     * In layout, x-axis will be along lines, y-axis will be on sides, and z-axis will be used for height.
     * <p>
     * Voxels alitude (z-coordinates) is taken from given heightmap.
     *
     * @param selection selection of models to render
     * @param builders layout to build along the linestrings
     * @param heightmapSpec heightmap on which draw lines
     * @param widthValue width value, if null, layout natural width (y-size) is used
     */

    public RenderLines2dTask(
        ModelSelection selection,
        LayoutBuildersList builders,
        ReadableHeightmapSpec heightmapSpec,
        ModelValue widthValue
    ) {
        super(Shape2dConvertibleModel.class, selection);

        this.builders = builders;
        this.heightmapSpec = heightmapSpec;
        this.widthValue = widthValue;
    }

    /*
    TODO: Should we check root builders policies ?
    They must be : x: ADJUST, y: KEEP/ADJUST (depending on widthValue null or not), z: KEEP
    For now, params takes care of that.
     */

    @Override
    protected void run(Shape2dConvertibleModel model, GenerationTile tile) {

        if (builders.isEmpty())
            // Nothing to build!
            return;

        Optional<Integer> width = Optional.empty();
        if (widthValue != null) {
            width = widthValue.getAsInt(model);

            if (width.isEmpty())
                // Nothing to build either if width specified but with no value
                return;
        }

        WorldBBox3d limits = builders.commonMinimumLimits();

        // If a width value is used, we use it as sizeY (and set origin to 0) or we use values from layout limits.
        int sizeY = width.orElse(limits.sizeY());
        int originY = width.isEmpty() ? limits.minY() : 0;

        ReadableHeightmap heightmap = tile.heightmap(heightmapSpec);

        // TODO: Make it possible to build per segment instead of per linestring

        for (LineString2d lineString : model.toShape2d().lineStrings()) {
            int sizeX = (int) Math.ceil(lineString.length());

            // Don't draw single point line strings (no length, only empty builder would fit)
            if (sizeX == 0)
                return;

            Structure structure = builders.build(
                // On x-axis (along line), we accept shorter structure as we will stretch it anyway
                (builder) -> builder.xAxis().maxSizeFittingUnder(sizeX),
                // On y-axis (accross line), we use either width value or layout width
                (builder) -> sizeY,
                // On z-axis, always is layout height
                (builder) -> limits.sizeZ()
            );

            if (structure == null) {
                System.out.println("Could not build linear structure");
                return;
            }

            // Stretch structure along x-axis
            double xRatio = structure.limits().maxX() / (double) sizeX;

            // Adapt voxelizer to structure size
            ThickLinearIndexedVoxelizer2d voxelizer = new ThickLinearIndexedVoxelizer2d(structure.limits().sizeY());

            // Always align layout center to the line axis.
            double yOffset = 0.5 * sizeY + originY;

            for (IndexedPosition2d pos : tile.limits().to2d().filterInside(voxelizer.voxelize(lineString))) {
                int x = (int) Math.floor(pos.index() * xRatio);
                int y = (int) Math.floor(pos.distance() + yOffset);
                for (int z = structure.limits().minZ(); z <= structure.limits().maxZ(); z++)
                    structure.get(x, y, z).place(tile.voxels(), pos.coords().x(), pos.coords().y(), heightmap.get(pos.coords()) + z);
            }
        }
    }
}
