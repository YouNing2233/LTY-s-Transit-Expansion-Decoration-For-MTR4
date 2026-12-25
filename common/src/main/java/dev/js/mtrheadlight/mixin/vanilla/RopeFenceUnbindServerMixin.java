package dev.js.mtrheadlight.mixin.vanilla;

import dev.js.mtrheadlight.railing.RopeFenceBlock;
import dev.js.mtrheadlight.railing.RopeFenceBlockEntity;
import dev.js.mtrheadlight.railing.RopeSegmentBlock;
import dev.js.mtrheadlight.railing.RopeSegmentBlockEntity;
import net.minecraft.block.BlockState;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.PlayerActionC2SPacket;
import net.minecraft.network.packet.s2c.play.BlockUpdateS2CPacket;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.network.ServerPlayerInteractionManager;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayerInteractionManager.class)
public abstract class RopeFenceUnbindServerMixin {

    @Shadow
    protected ServerWorld world;

    @Shadow
    @Final
    protected ServerPlayerEntity player;

    @Inject(method = "processBlockBreakingAction", at = @At("HEAD"), cancellable = true)
    private void mtrlte$ropeUnbind(final BlockPos pos, final PlayerActionC2SPacket.Action action,
                                   final Direction direction, final int worldHeight, final int sequence,
                                   final CallbackInfo ci) {
        if (action != PlayerActionC2SPacket.Action.START_DESTROY_BLOCK) {
            return;
        }
        if (pos == null || this.world == null || this.player == null || pos.getY() >= worldHeight) {
            return;
        }

        if (this.player.isSpectator()) {
            return;
        }
        if (!this.world.isChunkLoaded(pos.getX() >> 4, pos.getZ() >> 4)) {
            return;
        }
        final BlockState state = this.world.getBlockState(pos);
        if (state.getBlock() instanceof RopeSegmentBlock) {

            this.player.networkHandler.sendPacket(new BlockUpdateS2CPacket(pos, state));
            if (this.world.getBlockEntity(pos) instanceof RopeSegmentBlockEntity be) {
                final Packet<ClientPlayPacketListener> update = be.toUpdatePacket();
                if (update != null) {
                    this.player.networkHandler.sendPacket(update);
                }
            }
            ci.cancel();
            return;
        }
        if (!this.player.isSneaking()) {
            return;
        }
        if (!(state.getBlock() instanceof RopeFenceBlock)) {
            return;
        }
        if (!this.world.canPlayerModifyAt(this.player, pos)) {
            return;
        }

        this.player.networkHandler.sendPacket(new BlockUpdateS2CPacket(pos, state));
        if (this.world.getBlockEntity(pos) instanceof RopeFenceBlockEntity be) {
            final Packet<ClientPlayPacketListener> update = be.toUpdatePacket();
            if (update != null) {
                this.player.networkHandler.sendPacket(update);
            }
        }
        RopeFenceBlock.handleUnbindClick(this.player, this.world, pos);
        ci.cancel();
    }
}
