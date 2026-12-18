package fr.ign.voxatile.core.parameters.placeables.layouts;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;

import fr.ign.voxatile.core.generation.Generation;
import fr.ign.voxatile.core.parameters.JsonWrapper;
import fr.ign.voxatile.core.placeables.layouts.LayoutBuildersList;
import fr.ign.voxatile.core.placeables.layouts.UnbuildableLayoutException;

/**
 * Parameters for a {@link LayoutBuildersList}.
 */
@JsonWrapper
public class LayoutBuildersListParams {
    /**
     * List of layout builders parameters.
     */
    @JsonSetter(nulls = Nulls.FAIL, contentNulls = Nulls.FAIL)
    @JsonFormat(with = JsonFormat.Feature.ACCEPT_SINGLE_VALUE_AS_ARRAY)
    public List<LayoutBuilderParams> builders;

    /**
     * Validates parameters.
     *
     * @throws IllegalArgumentException if invalid
     */
    public void validate() {
        builders.forEach(LayoutBuilderParams::validate);
    }

    /**
     * Creates new {@link LayoutBuildersList} out of parameters.
     * @param generation the generation context.
     * @param rootPolicies root axis policies for the builders.
     * @return layout builders list
     */
    public LayoutBuildersList create(Generation generation, LayoutBuilderParams.AxesPolicies rootPolicies) {
        return new LayoutBuildersList(builders.stream().map(builder -> {
            try {
                return builder.createBuilder(generation.seed(), rootPolicies);
            } catch (UnbuildableLayoutException e) {
                throw new IllegalArgumentException(e);
            }
        }).toList());
    }
}
