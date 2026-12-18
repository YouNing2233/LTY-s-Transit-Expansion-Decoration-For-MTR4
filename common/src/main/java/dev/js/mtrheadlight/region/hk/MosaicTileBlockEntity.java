
package dev.js.mtrheadlight.region.hk;

import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.util.math.BlockPos;
import org.jetbrains.annotations.Nullable;

public class MosaicTileBlockEntity extends BlockEntity {

    public static final int TILES = 384;
    private static final String TAG_COLORS = "Colors";

    private final int[] colors = new int[TILES];

    public MosaicTileBlockEntity(final BlockPos pos, final BlockState state) {
        super(HkMosaicTiles.entityType(), pos, state);
    }

    public int colorOf(final int tile) {
        return tile >= 0 && tile < TILES ? this.colors[tile] : 0;
    }

    public void apply(final int[] indices, final int[] rgb) {
        for (int i = 0; i < indices.length && i < rgb.length; i++) {
            final int index = indices[i];
            if (index >= 0 && index < TILES) {
                this.colors[index] = rgb[i] & 0xFFFFFF;
            }
        }
        this.markDirty();
        this.sync();
    }

    private void sync() {
        if (this.world == null || this.world.isClient) {
            return;
        }
        final BlockState state = this.getCachedState();

        this.world.updateListeners(this.pos, state, state, 3);
        this.world.markDirty(this.pos);
    }

    @Override
    public void readNbt(final NbtCompound nbt) {
        super.readNbt(nbt);
        final int[] stored = nbt.getIntArray(TAG_COLORS);
        final int[] previous = this.colors.clone();
        java.util.Arrays.fill(this.colors, 0);
        System.arraycopy(stored, 0, this.colors, 0, Math.min(stored.length, TILES));

        if (!java.util.Arrays.equals(previous, this.colors)
                && this.world != null && this.world.isClient) {
            MosaicClient.scheduleRerender(this.getPos());
        }
    }

    @Override
    public void writeNbt(final NbtCompound nbt) {
        super.writeNbt(nbt);
        nbt.putIntArray(TAG_COLORS, this.colors.clone());
    }

    @Nullable
    @Override
    public BlockEntityUpdateS2CPacket toUpdatePacket() {
        return BlockEntityUpdateS2CPacket.create(this);
    }

    @Override
    public NbtCompound toInitialChunkDataNbt() {
        return this.createNbt();
    }
}
