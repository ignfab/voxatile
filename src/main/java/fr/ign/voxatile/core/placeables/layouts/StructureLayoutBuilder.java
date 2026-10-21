package fr.ign.voxatile.core.placeables.layouts;

import fr.ign.voxatile.core.placeables.LayoutStructure;
import fr.ign.voxatile.core.placeables.PlaceableStructure;
import fr.ign.voxatile.core.placeables.Structure;
import fr.ign.voxatile.core.utils.axis.Axis;
import fr.ign.voxatile.core.utils.axis.mappers.AxisMapper;
import fr.ign.voxatile.core.utils.axis.mappers.builders.AxisMapperBuilder;
import fr.ign.voxatile.core.utils.axis.mappers.builders.ConstantAxisMapperBuilder;
import fr.ign.voxatile.core.utils.axis.mappers.builders.DelegateAxisMapperBuilder;
import fr.ign.voxatile.core.utils.axis.mappers.builders.StretcherAxisMapperBuilder;

/**
 * This makes a {@link PlaceableStructure} resizable by allowing at most one stretchable band of the structure per axis (e.g. a column at x = 2 and a row at z = 1), effectively making it a Layout Builder.
 */
public class StructureLayoutBuilder extends LayoutBuilder {
    private final Structure structure;

    /**
     * Creates a new {@link StructureLayoutBuilder}.
     *
     * @param structure the {@link PlaceableStructure} to make resizable.
     * @param axisX the band along x-axis to make stretchable. A {@code null} value makes it not stretchable along x-axis.
     * @param axisY the band along y-axis to make stretchable. A {@code null} value makes it not stretchable along y-axis.
     * @param axisZ the band along z-axis to make stretchable. A {@code null} value makes it not stretchable along z-axis.
     * @throws UnbuildableLayoutException if unable to create with provided arguments.
     */
    public StructureLayoutBuilder(Structure structure, StretchAxis axisX, StretchAxis axisY, StretchAxis axisZ) throws UnbuildableLayoutException {
        super(
            createAndCheck(structure.limits().minX(), structure.limits().maxX(), axisX, Axis.X),
            createAndCheck(structure.limits().minY(), structure.limits().maxY(), axisY, Axis.Y),
            createAndCheck(structure.limits().minZ(), structure.limits().maxZ(), axisZ, Axis.Z)
        );
        this.structure = structure;
    }

    private static AxisMapperBuilder createAndCheck(int min, int max, StretchAxis stretchAxis, Axis axis) throws UnbuildableLayoutException {
        ConstantAxisMapperBuilder base = new ConstantAxisMapperBuilder(max - min + 1, min);

        if (stretchAxis == null)
            return new DelegateAxisMapperBuilder(base);

        if (stretchAxis.stretchPosition > max || stretchAxis.stretchPosition < min)
            throw new UnbuildableLayoutException(
                "\"at\" value (%d) is outside structure (%d to %d) for axis %s".formatted(
                    stretchAxis.stretchPosition, min, max, axis
                )
            );

        return new StretcherAxisMapperBuilder(base, stretchAxis.stretchPosition, stretchAxis.minStretch, stretchAxis.maxStretch);
    }

    @Override
    public Structure build(int sizeX, int sizeY, int sizeZ) throws UnbuildableLayoutException {
        // There is redundancy with DefaultLayoutStructure.
        // Fow now, it is accepted as DefaultLayoutStructure is builder to builder and this class structure to builder
        AxisMapper axisX = xAxis().build(sizeX);
        AxisMapper axisY = yAxis().build(sizeY);
        AxisMapper axisZ = zAxis().build(sizeZ);


        // StretcherAxisMapperBuilder can have a size of zero. (Stretchable, length of 1, asked 0)
        if (axisX.intervals().length == 0 || axisY.intervals().length == 0 || axisZ.intervals().length == 0)
            return PlaceableStructure.EMPTY;

        Structure[][][] structures = new Structure[1][1][1];
        structures[0][0][0] = structure;

        return new LayoutStructure(structures, axisX, axisY, axisZ);
    }

    /**
     * Defines a stretchable band along a given axis.
     *
     * @param stretchPosition the coordinate of the band to stretch. Must be within structure limits.
     * @param minStretch minimum repetitions. May be 0 if the structure size along the given axis is greater than 0. On that particular case, the structure may be squeezed.
     * @param maxStretch maximum repetitions.
     */
    public record StretchAxis(int stretchPosition, int minStretch, int maxStretch) {
        /**
         * Creates a new {@code StretchAxis} record stretchable from 1 to max integer.
         * @param stretchPosition Stretch position
         */
        public StretchAxis(int stretchPosition) {
            this(stretchPosition, 1, Integer.MAX_VALUE);
        }
    }
}
