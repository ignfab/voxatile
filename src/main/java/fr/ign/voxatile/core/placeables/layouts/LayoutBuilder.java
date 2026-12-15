package fr.ign.voxatile.core.placeables.layouts;

import fr.ign.voxatile.core.placeables.Structure;
import fr.ign.voxatile.core.utils.axis.mappers.builders.AxisMapperBuilder;
import fr.ign.voxatile.core.utils.world3d.WorldBBox3d;

/**
 * A structure layout builder based on axis mappers.
 */
public abstract class LayoutBuilder {
    private final AxisMapperBuilder xAxis;
    private final AxisMapperBuilder yAxis;
    private final AxisMapperBuilder zAxis;

    /**
     * Creates a new {@code LayoutBuilder}.
     *
     * @param xAxis axis builder for x-axis
     * @param yAxis axis builder for y-axis
     * @param zAxis axis builder for z-axis
     */
    protected LayoutBuilder(
        AxisMapperBuilder xAxis,
        AxisMapperBuilder yAxis,
        AxisMapperBuilder zAxis
    ) {
        this.xAxis = xAxis;
        this.yAxis = yAxis;
        this.zAxis = zAxis;
    }

    /**
     * {@return X-axis mapper builder}
     */
    public AxisMapperBuilder xAxis() {
        return xAxis;
    }

    /**
     * {@return Y-axis mapper builder}
     */
    public AxisMapperBuilder yAxis() {
        return yAxis;
    }

    /**
     * {@return Z-axis mapper builder}
     */
    public AxisMapperBuilder zAxis() {
        return zAxis;
    }

    /**
     * {@return minimum limits that would contain resulting structure}
     */
    public WorldBBox3d minimumLimits() {
        return new WorldBBox3d(
            xAxis().origin(),
            yAxis().origin(),
            zAxis().origin(),
            xAxis().minimumSize(),
            yAxis().minimumSize(),
            zAxis().minimumSize()
        );
    }

    /**
     * Builds a structure of given size.
     *
     * @param sizeX Size along x-axis
     * @param sizeY Size along y-axis
     * @param sizeZ Size along z-axis
     *
     * @return built structure
     *
     * @throws UnbuildableLayoutException if structure cannot be built
     */
    public abstract Structure build(int sizeX, int sizeY, int sizeZ) throws UnbuildableLayoutException;
}
