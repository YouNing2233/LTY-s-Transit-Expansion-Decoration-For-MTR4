package dev.js.mtrheadlight.mixin.vanilla;

import dev.js.mtrheadlight.railing.RopeFenceBlock;
import dev.js.mtrheadlight.railing.RopeSegmentBlock;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.network.packet.c2s.play.PlayerActionC2SPacket;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientPlayerInteractionManager.class)
public abstract class RopeFenceUnbindClientMixin {

    @Shadow
    @Final
    private MinecraftClient client;

    private boolean mtrlte$isRopeSegment(final BlockPos pos) {
        if (this.client == null || this.client.world == null || pos == null) {
            return false;
        }
        return this.client.world.getBlockState(pos).getBlock() instanceof RopeSegmentBlock;
    }

    private boolean mtrlte$isSneakOnRopeNode(final BlockPos pos) {
        if (this.client == null || this.client.player == null || this.client.world == null || pos == null) {
            return false;
        }
        final ClientPlayerEntity player = this.client.player;
        if (!player.isSneaking() || player.isSpectator()) {
            return false;
        }
        final BlockState state = this.client.world.getBlockState(pos);
        return state.getBlock() instanceof RopeFenceBlock;
    }

    @Inject(method = "attackBlock", at = @At("HEAD"), cancellable = true)
    private void mtrlte$ropeUnbindAttack(final BlockPos pos, final Direction direction,
                                         final CallbackInfoReturnable<Boolean> cir) {
        if (mtrlte$isRopeSegment(pos)) {

            cir.setReturnValue(false);
            cir.cancel();
            return;
        }
        if (!mtrlte$isSneakOnRopeNode(pos)) {
            return;
        }

        ((RopeFenceClientInteractionAccessor) (Object) this).mtrlte$sendSequencedPacket(
                this.client.world,
                sequence -> new PlayerActionC2SPacket(PlayerActionC2SPacket.Action.START_DESTROY_BLOCK,
                        pos, direction, sequence));
        cir.setReturnValue(false);
        cir.cancel();
    }

    @Inject(method = "updateBlockBreakingProgress", at = @At("HEAD"), cancellable = true)
    private void mtrlte$ropeUnbindHold(final BlockPos pos, final Direction direction,
                                       final CallbackInfoReturnable<Boolean> cir) {
        if (mtrlte$isRopeSegment(pos) || mtrlte$isSneakOnRopeNode(pos)) {
            cir.setReturnValue(false);
            cir.cancel();
        }
    }
}
