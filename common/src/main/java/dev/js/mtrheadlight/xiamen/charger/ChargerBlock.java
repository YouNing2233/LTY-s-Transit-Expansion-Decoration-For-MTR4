
package dev.js.mtrheadlight.xiamen.charger;

import com.mojang.serialization.MapCodec;
import java.util.List;

import dev.js.mtrheadlight.bind.MtrBalance;
import dev.js.mtrheadlight.rawmodel.RawModelJson;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.BlockState;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.DirectionProperty;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

public class ChargerBlock extends HorizontalFacingBlock implements BlockEntityProvider {

    @Override
    protected MapCodec<? extends ChargerBlock> getCodec() {
        return createCodec(settings -> new ChargerBlock(settings, this.top, this.rawModel, this.tooltipKey));
    }

    public static final DirectionProperty FACING = HorizontalFacingBlock.FACING;

    public static final int TOP_LUMINANCE = 7;

    private static final float[] FALLBACK_BOX = {3.0F, 0.0F, 3.0F, 13.0F, 16.0F, 13.0F};

    private final boolean top;

    private final String rawModel;

    private final VoxelShape[] shapes = new VoxelShape[4];

    private final String tooltipKey;

    public ChargerBlock(final AbstractBlock.Settings settings, final boolean top,
                        final String rawModel, final String tooltipKey) {
        super(settings);
        this.top = top;
        this.rawModel = rawModel;
        this.tooltipKey = tooltipKey;

        this.setDefaultState(this.stateManager.getDefaultState().with(FACING, Direction.NORTH));

        final float[] bounds = RawModelJson.bounds(RawModelJson.id(rawModel));
        final float[] box = bounds == null ? FALLBACK_BOX : bounds;
        for (int i = 0; i < 4; i++) {
            this.shapes[i] = rotatedBox(box, i);
        }
    }

    public String rawModel() {
        return this.rawModel;
    }

    public boolean isTop() {
        return this.top;
    }

    private static VoxelShape box(final double x1, final double x2, final double y1, final double y2,
                                  final double z1, final double z2) {
        return Block.createCuboidShape(x1, y1, z1, x2, y2, z2);
    }

    private static VoxelShape rotatedBox(final float[] b, final int quarterTurns) {
        final double x1 = b[0];
        final double y1 = b[1];
        final double z1 = b[2];
        final double x2 = b[3];
        final double y2 = b[4];
        final double z2 = b[5];
        return switch (quarterTurns & 3) {
            case 1 -> box(16.0D - z2, 16.0D - z1, y1, y2, x1, x2);
            case 2 -> box(16.0D - x2, 16.0D - x1, y1, y2, 16.0D - z2, 16.0D - z1);
            case 3 -> box(z1, z2, y1, y2, 16.0D - x2, 16.0D - x1);
            default -> box(x1, x2, y1, y2, z1, z2);
        };
    }

    private static int quarterTurns(final Direction facing) {
        return switch (facing) {
            case WEST -> 1;
            case NORTH -> 2;
            case EAST -> 3;
            default -> 0;
        };
    }

    @Override
    protected void appendProperties(final StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getPlacementState(final ItemPlacementContext context) {
        return this.getDefaultState().with(FACING, context.getHorizontalPlayerFacing().getOpposite());
    }

    @Override
    public VoxelShape getOutlineShape(final BlockState state, final BlockView world, final BlockPos pos,
                                      final ShapeContext context) {
        return this.shapes[quarterTurns(state.get(FACING))];
    }

    @Override
    public VoxelShape getCollisionShape(final BlockState state, final BlockView world, final BlockPos pos,
                                        final ShapeContext context) {
        return this.shapes[quarterTurns(state.get(FACING))];
    }

    @Override
    public VoxelShape getCullingShape(final BlockState state, final BlockView world, final BlockPos pos) {
        return VoxelShapes.empty();
    }

    @Override
    public BlockEntity createBlockEntity(final BlockPos pos, final BlockState state) {
        return new ChargerBlockEntity(pos, state);
    }

    @Override
    public ActionResult onUse(final BlockState state, final World world, final BlockPos pos,
                              final PlayerEntity player, final Hand hand, final BlockHitResult hit) {
        if (!this.top || hand != Hand.MAIN_HAND) {
            return ActionResult.PASS;
        }

        if (world.isClient) {
            return ActionResult.SUCCESS;
        }

        final ItemStack held = player.getStackInHand(hand);
        if (held.getItem() instanceof PowerBankItem) {
            if (player.isSneaking()) {

                forceBuyout(world, pos, player, held);
            } else {
                returnPowerBank(world, pos, player, held);
            }
            return ActionResult.SUCCESS;
        }
        if (!held.isEmpty()) {
            player.sendMessage(Text.translatable("message.mtrlte.charger.hand_not_empty"), true);
            return ActionResult.SUCCESS;
        }

        rentPowerBank(world, pos, player);
        return ActionResult.SUCCESS;
    }

    private static void forceBuyout(final World world, final BlockPos pos, final PlayerEntity player,
                                    final ItemStack held) {
        if (PowerBankItem.isDamaged(held)) {
            player.sendMessage(Text.translatable("message.mtrlte.charger.damaged_not_returnable")
                    .formatted(Formatting.RED), false);
            return;
        }
        if (!PowerBankItem.isRented(held)) {
            player.sendMessage(Text.translatable("message.mtrlte.charger.returned_free",
                    MtrBalance.get(world, player)), true);
            return;
        }
        if (PowerBankItem.isOverdueSettled(held)) {
            player.sendMessage(Text.translatable("message.mtrlte.charger.overdue_again",
                    PowerBankItem.heldHours(held, System.currentTimeMillis()),
                    PowerBankItem.buyoutFee()).formatted(Formatting.RED), false);
            return;
        }
        final int fee = PowerBankItem.buyoutFee();
        final int before = MtrBalance.get(world, player);
        if (before < fee) {
            player.sendMessage(Text.translatable("message.mtrlte.charger.buyout_no_money",
                    fee, before).formatted(Formatting.RED), false);
            return;
        }
        final int after = MtrBalance.add(world, player, -fee);
        if (after != before - fee) {
            player.sendMessage(Text.translatable("message.mtrlte.charger.buyout_failed",
                    fee).formatted(Formatting.RED), false);
            return;
        }
        PowerBankItem.markOverdueSettled(held);
        ding(world, pos);
        player.sendMessage(Text.translatable("message.mtrlte.charger.bought_out", fee, after), false);
    }

    private static void rentPowerBank(final World world, final BlockPos pos, final PlayerEntity player) {
        if (findRented(player) != null) {
            player.sendMessage(Text.translatable("message.mtrlte.charger.already_rented"), true);
            return;
        }
        final int balance = MtrBalance.get(world, player);
        if (balance < 0) {
            player.sendMessage(Text.translatable("message.mtrlte.charger.negative_balance", balance), true);
            return;
        }

        final ItemStack powerBank = PowerBankItem.rented(ChargerObjects.powerBankItem(),
                System.currentTimeMillis());
        if (!player.getInventory().insertStack(powerBank)) {
            player.dropItem(powerBank, false);
        }
        ding(world, pos);
        player.sendMessage(Text.translatable("message.mtrlte.charger.rented"), true);

        player.sendMessage(Text.translatable("message.mtrlte.charger.rule",
                PowerBankItem.GRACE_MINUTES, PowerBankItem.PERIOD_MINUTES, PowerBankItem.feePerPeriod(),
                PowerBankItem.MAX_PERIODS, PowerBankItem.maxFee(),
                PowerBankItem.OVERDUE_HOURS, PowerBankItem.buyoutFee()), false);
    }

    private static void returnPowerBank(final World world, final BlockPos pos, final PlayerEntity player,
                                        final ItemStack held) {
        if (PowerBankItem.isDamaged(held)) {

            player.sendMessage(Text.translatable("message.mtrlte.charger.damaged_not_returnable")
                    .formatted(Formatting.RED), false);
            return;
        }
        if (!PowerBankItem.isRented(held)) {

            held.decrement(1);
            ding(world, pos);
            player.sendMessage(Text.translatable("message.mtrlte.charger.returned_free",
                    MtrBalance.get(world, player)), true);
            return;
        }

        final long now = System.currentTimeMillis();

        if (PowerBankItem.isOverdue(held, now)) {
            rejectOverdue(world, player, held, now);
            return;
        }

        final long minutes = PowerBankItem.heldMinutes(held, now);
        final long periods = PowerBankItem.billedPeriods(held, now);
        final int fee = PowerBankItem.fee(held, now);
        final int balance = MtrBalance.add(world, player, -fee);

        held.decrement(1);
        ding(world, pos);
        player.sendMessage(Text.translatable("message.mtrlte.charger.returned",
                minutes, periods, fee, balance), true);
    }

    private static void rejectOverdue(final World world, final PlayerEntity player,
                                      final ItemStack held, final long now) {
        final long hours = PowerBankItem.heldHours(held, now);
        if (PowerBankItem.isOverdueSettled(held)) {

            player.sendMessage(Text.translatable("message.mtrlte.charger.overdue_again",
                    hours, PowerBankItem.buyoutFee()).formatted(Formatting.RED), false);
            return;
        }

        final int before = MtrBalance.get(world, player);
        final int after = MtrBalance.add(world, player, -PowerBankItem.buyoutFee());
        if (after != before - PowerBankItem.buyoutFee()) {

            player.sendMessage(Text.translatable("message.mtrlte.charger.overdue_failed",
                    hours, PowerBankItem.buyoutFee()).formatted(Formatting.RED), false);
            return;
        }
        PowerBankItem.markOverdueSettled(held);
        player.sendMessage(Text.translatable("message.mtrlte.charger.overdue",
                hours, PowerBankItem.buyoutFee(), after).formatted(Formatting.RED), false);
    }

    private static void ding(final World world, final BlockPos pos) {
        world.playSound(null, pos, SoundEvents.BLOCK_NOTE_BLOCK_BELL.value(),
                SoundCategory.BLOCKS, 0.9F, 1.4F);
        world.playSound(null, pos, SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP,
                SoundCategory.BLOCKS, 0.7F, 1.2F);
    }

    private static ItemStack findRented(final PlayerEntity player) {
        final ItemStack offHand = player.getOffHandStack();
        if (isOwing(offHand)) {
            return offHand;
        }
        for (int slot = 0; slot < player.getInventory().size(); slot++) {
            final ItemStack stack = player.getInventory().getStack(slot);
            if (isOwing(stack)) {
                return stack;
            }
        }
        return null;
    }

    private static boolean isOwing(final ItemStack stack) {
        return stack.getItem() instanceof PowerBankItem && PowerBankItem.isRented(stack)
                && !PowerBankItem.isOverdueSettled(stack) && !PowerBankItem.isDamaged(stack);
    }

    @Override
    public void appendTooltip(final ItemStack stack, final BlockView world,
                              final List<Text> tooltip, final TooltipContext context) {
        if (this.tooltipKey != null) {
            tooltip.add(Text.translatable(this.tooltipKey).formatted(Formatting.GRAY));
        }
    }
}
