
package dev.js.mtrheadlight.xiamen.charger;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.util.math.BlockPos;

public class ChargerBlockEntity extends BlockEntity {

    public ChargerBlockEntity(final BlockPos pos, final BlockState state) {
        super(ChargerObjects.blockEntityType(), pos, state == null ? Blocks.AIR.getDefaultState() : state);
    }
}
