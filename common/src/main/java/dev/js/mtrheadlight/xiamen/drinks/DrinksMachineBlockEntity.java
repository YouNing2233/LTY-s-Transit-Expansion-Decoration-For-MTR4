
package dev.js.mtrheadlight.xiamen.drinks;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.BlockPos;

public class DrinksMachineBlockEntity extends BlockEntity {

    private static final String NBT_PRESET = "PotionPreset";

    private DrinksMachinePotions.Preset preset = DrinksMachinePotions.Preset.MIXED;

    public DrinksMachineBlockEntity(final BlockPos pos, final BlockState state) {
        super(DrinksMachineObjects.blockEntityType(), pos, state == null ? Blocks.AIR.getDefaultState() : state);
    }

    public DrinksMachinePotions.Preset getPreset() {
        return this.preset;
    }

    public void setPreset(final DrinksMachinePotions.Preset preset) {
        this.preset = preset;
        this.markDirty();
        if (this.world != null && !this.world.isClient) {

            this.world.updateListeners(this.pos, this.getCachedState(), this.getCachedState(), 3);
        }
    }

    @Override
    public void readNbt(final NbtCompound nbt) {
        super.readNbt(nbt);
        if (nbt.contains(NBT_PRESET)) {
            this.preset = DrinksMachinePotions.Preset.byId(nbt.getString(NBT_PRESET));
        }
    }

    @Override
    protected void writeNbt(final NbtCompound nbt) {
        super.writeNbt(nbt);
        nbt.putString(NBT_PRESET, this.preset.id());
    }
}
