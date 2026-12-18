package fr.ign.voxatile.core.parameters.placeables.layouts;

import java.util.List;

/**
 * Class providing valid and invalid {@link TestingLayoutBuilderParams} for tests.
 */
public class TestingLayoutBuildersListParams extends LayoutBuildersListParams {
    /**
     * An invalid testing placeable params.
     */
    public static final TestingLayoutBuildersListParams INVALID = new TestingLayoutBuildersListParams(TestingLayoutBuilderParams.INVALID);
    /**
     * A valid testing placeable params.
     */
    public static final TestingLayoutBuildersListParams VALID = new TestingLayoutBuildersListParams(TestingLayoutBuilderParams.VALID);

    /**
     * Creates a new {@code TestingLayoutBuildersListParams} with one layout builder params.
     * @param builder
     */
    public TestingLayoutBuildersListParams(LayoutBuilderParams builder) {
        this.builders = List.of(builder);
    }
}
