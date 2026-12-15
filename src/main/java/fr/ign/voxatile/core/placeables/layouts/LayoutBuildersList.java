package fr.ign.voxatile.core.placeables.layouts;

import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.function.ToIntFunction;

import fr.ign.voxatile.core.placeables.Structure;
import fr.ign.voxatile.core.utils.iterator.Iterables;
import fr.ign.voxatile.core.utils.world3d.WorldBBox3d;

/**
 * A list of {@link LayoutBuilder} (likely to be tried in sequence).
*/
public class LayoutBuildersList implements Iterable<LayoutBuilder> {
    private List<LayoutBuilder> builders;

    /**
     * Creates a new {@code LayoutBuildersList} from a list of {@link LayoutBuilder}.
     * @param builders List of builders
     */
    public LayoutBuildersList(List<LayoutBuilder> builders) {
        this.builders = builders;
    }

    /**
     * Creates a new {@code LayoutBuildersList} from a single {@link LayoutBuilder}.
     * @param builder
     */
    public LayoutBuildersList(LayoutBuilder builder) {
        this(Collections.singletonList(builder));
    }

    /**
     * {@return union of minimum limits of all underlying builders}
     */
    public WorldBBox3d commonMinimumLimits() {
        return WorldBBox3d.surrounding(
            Iterables.remap(builders, LayoutBuilder::minimumLimits)
        );
    }

    /**
     * {@return true if there is no layout builders in list}
     */
    public boolean isEmpty() {
        return builders.isEmpty();
    }

    /**
     * Build a structure trying each layout builder in list order.
     * First succeeding layout builder will be used to create resulting structure.
     * If all builders fail, nothing will be built.
     * @param xSizeProvider A function returning x-axis size from builder
     * @param ySizeProvider A function returning y-axis size from builder
     * @param zSizeProvider A function returning z-axis size from builder
     * @return a structure if a builder succeeded, or nil.
     */
    public Structure build(
        ToIntFunction<LayoutBuilder> xSizeProvider,
        ToIntFunction<LayoutBuilder> ySizeProvider,
        ToIntFunction<LayoutBuilder> zSizeProvider
    ) {
        for (LayoutBuilder builder : builders) {
            try {
                return builder.build(
                    xSizeProvider.applyAsInt(builder),
                    ySizeProvider.applyAsInt(builder),
                    zSizeProvider.applyAsInt(builder)
                );
            } catch (UnbuildableLayoutException ignored) {}
        }
        // Could not build anything
        return null;
    }

    @Override
    public Iterator<LayoutBuilder> iterator() {
        return builders.iterator();
    };
}
