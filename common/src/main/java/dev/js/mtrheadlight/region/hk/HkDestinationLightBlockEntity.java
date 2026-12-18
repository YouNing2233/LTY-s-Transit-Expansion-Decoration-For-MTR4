
package dev.js.mtrheadlight.region.hk;

import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.util.math.BlockPos;

public class HkDestinationLightBlockEntity extends BlockEntity {

    public HkDestinationLightBlockEntity(final BlockPos pos, final BlockState state) {
        super(HkDestinationLights.entityType(), pos, state);
    }
}
