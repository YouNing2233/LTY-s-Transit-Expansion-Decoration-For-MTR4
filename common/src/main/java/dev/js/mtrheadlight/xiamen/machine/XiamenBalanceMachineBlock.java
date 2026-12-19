
package dev.js.mtrheadlight.xiamen.machine;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

public class XiamenBalanceMachineBlock extends XiamenMachineBlock implements BlockEntityProvider {

    @Override
    protected MapCodec<? extends XiamenBalanceMachineBlock> getCodec() {
        return createCodec(XiamenBalanceMachineBlock::new);
    }

    private static final double[] LOWER_BOX = {1.0D, 15.0D, 0.0D, 13.42D};
    private static final double[] UPPER_BOX = {1.0D, 15.0D, 0.0D, 11.7D};

    public XiamenBalanceMachineBlock(final AbstractBlock.Settings settings) {

        super(screenGlow(settings), LOWER_BOX, UPPER_BOX, null);

    }

    @Override
    public BlockEntity createBlockEntity(final BlockPos pos, final BlockState state) {
        return new XiamenBalanceMachineBlockEntity(pos, state);
    }

    @Override
    public ActionResult onUse(final BlockState state, final World world, final BlockPos pos,
                              final PlayerEntity player, final Hand hand, final BlockHitResult hit) {
        if (hand != Hand.MAIN_HAND) {
            return ActionResult.PASS;
        }

        if (world.isClient) {
            return ActionResult.SUCCESS;
        }

        world.playSound(null, pos,
                net.minecraft.sound.SoundEvent.of(new net.minecraft.util.Identifier("mtrlte", "ticket_processor_entry")),
                net.minecraft.sound.SoundCategory.BLOCKS, 0.7F, 1.0F);
        player.sendMessage(Text.translatable("message.mtrlte.balance_machine", balanceOf(world, player)), true);
        return ActionResult.SUCCESS;
    }

    private static int balanceOf(final World world, final PlayerEntity player) {
        return dev.js.mtrheadlight.bind.MtrBalance.get(world, player);
    }
}
