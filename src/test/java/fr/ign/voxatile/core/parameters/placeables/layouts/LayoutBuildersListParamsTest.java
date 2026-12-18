package fr.ign.voxatile.core.parameters.placeables.layouts;

import java.util.LinkedList;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class LayoutBuildersListParamsTest {

    @Test
    void testValidate() {
        LayoutBuildersListParams params = new LayoutBuildersListParams();
        params.builders = new LinkedList<>();

        // Empty list
        assertDoesNotThrow(params::validate);

        // Valid list
        params.builders.add(TestingLayoutBuilderParams.VALID);
        assertDoesNotThrow(params::validate);

        // Invalid list
        params.builders.add(TestingLayoutBuilderParams.INVALID);
        assertThrows(IllegalArgumentException.class, params::validate);
    }
}
