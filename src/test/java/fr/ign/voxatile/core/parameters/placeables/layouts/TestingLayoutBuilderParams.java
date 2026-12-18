package fr.ign.voxatile.core.parameters.placeables.layouts;

import fr.ign.voxatile.core.placeables.layouts.LayoutBuilder;
import fr.ign.voxatile.core.placeables.layouts.UnbuildableLayoutException;
import fr.ign.voxatile.core.utils.random.Seed;
/**
 * Class providing valid and invalid {@link TestingLayoutBuilderParams} for tests.
 */
public class TestingLayoutBuilderParams implements LayoutBuilderParams {
    /**
     * An invalid testing placeable params.
     */
    public static final TestingLayoutBuilderParams INVALID = new TestingLayoutBuilderParams.Invalid();
    /**
     * A valid testing placeable params.
     */
    public static final TestingLayoutBuilderParams VALID = new TestingLayoutBuilderParams();

    @Override
    public LayoutBuilder createBuilder(Seed seed, AxesPolicies policies) throws UnbuildableLayoutException {
        throw new UnsupportedOperationException("Unimplemented method 'createBuilder'");
    }

    static final class Invalid extends TestingLayoutBuilderParams {
        @Override
        public void validate() {
            throw new IllegalArgumentException();
        }
    }
}
