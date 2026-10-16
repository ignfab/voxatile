package fr.ign.voxatile.core.parameters.tasks;

import java.beans.ConstructorProperties;

import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;

import fr.ign.voxatile.core.generation.Generation;
import fr.ign.voxatile.core.parameters.placeables.PlaceableParams;
import fr.ign.voxatile.core.tasks.RenderPoints3dTask;
import fr.ign.voxatile.core.utils.execution.Task;

/**
 * Parameters for {@link RenderPoints3dTask}.
 */
public class RenderPoints3dTaskParams extends ModelTaskParams {

    /**
     * Placeable to place at points (required).
     */
    @JsonSetter(nulls = Nulls.FAIL)
    private PlaceableParams place;

    /**
     * Constructor used to ensure that the required fields are present during deserialization.
     *
     * @param place placeable to place at points
     */
    @ConstructorProperties({"place"})
    public RenderPoints3dTaskParams(PlaceableParams place) {
        this.place = place;
    }

    @Override
    public void validate() throws IllegalArgumentException {
        super.validate();
        place.validate();
    }

    @Override
    public Task create(Generation generation) {
        return new RenderPoints3dTask(
            models.create(generation),
            place.create(generation.seed())
        );
    }
}
