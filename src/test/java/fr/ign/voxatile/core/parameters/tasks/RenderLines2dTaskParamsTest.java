package fr.ign.voxatile.core.parameters.tasks;

import com.fasterxml.jackson.core.JsonProcessingException;
import org.junit.jupiter.api.Test;

import fr.ign.voxatile.core.parameters.heightmaps.TestingHeightmapParams;
import fr.ign.voxatile.core.parameters.models.TestingModelSelectionParams;
import fr.ign.voxatile.core.parameters.placeables.layouts.TestingLayoutBuildersListParams;
import fr.ign.voxatile.core.parameters.placeables.structures.TestingPlaceableStructureParams;

import static org.junit.jupiter.api.Assertions.*;

public class RenderLines2dTaskParamsTest {

    @Test
    public void testValidate() throws JsonProcessingException {
        RenderLines2dTaskParams params;

        // Check parameters exclusion (place or build, not both, not none)
        params = new RenderLines2dTaskParams(TestingHeightmapParams.VALID);
        assertThrows(IllegalArgumentException.class, params::validate);

        params = new RenderLines2dTaskParams(TestingHeightmapParams.VALID);
        params.place = TestingPlaceableStructureParams.VALID;
        params.build = TestingLayoutBuildersListParams.VALID;
        assertThrows(IllegalArgumentException.class, params::validate);

        params = new RenderLines2dTaskParams(TestingHeightmapParams.VALID);
        params.place = TestingPlaceableStructureParams.VALID;
        assertDoesNotThrow(params::validate);

        params = new RenderLines2dTaskParams(TestingHeightmapParams.VALID);
        params.build = TestingLayoutBuildersListParams.VALID;
        assertDoesNotThrow(params::validate);

        // Check any invalid members makes valid throw
        params = new RenderLines2dTaskParams(TestingHeightmapParams.VALID);
        params.place = TestingPlaceableStructureParams.VALID;
        params.models = TestingModelSelectionParams.INVALID;
        assertThrows(IllegalArgumentException.class, params::validate);

        params = new RenderLines2dTaskParams(TestingHeightmapParams.VALID);
        params.place = TestingPlaceableStructureParams.INVALID;
        assertThrows(IllegalArgumentException.class, params::validate);

        params = new RenderLines2dTaskParams(TestingHeightmapParams.VALID);
        params.build = TestingLayoutBuildersListParams.INVALID;
        assertThrows(IllegalArgumentException.class, params::validate);

        params = new RenderLines2dTaskParams(TestingHeightmapParams.INVALID);
        params.place = TestingPlaceableStructureParams.VALID;
        assertThrows(IllegalArgumentException.class, params::validate);
    }
}
