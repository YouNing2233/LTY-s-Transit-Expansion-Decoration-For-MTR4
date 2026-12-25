package dev.js.mtrheadlight.railing;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.BlockState;
import net.minecraft.block.MapColor;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

public class RopeFenceBlock extends Block implements BlockEntityProvider {

    public static final IntProperty ROTATION = IntProperty.of("rotation", 0, 7);

    public static final double CONNECTOR_Y = 17.3D;

    private static final double[][] CONNECTOR_CENTERS = {
            {6.8D, 8.0D},
            {8.0D, 6.8D},
            {8.0D, 9.2D},
            {9.2D, 8.0D}
    };

    private static final VoxelShape SHAPE = Block.createCuboidShape(6.5D, 0.0D, 6.5D, 9.5D, 16.0D, 9.5D);

    private static final VoxelShape COLLISION_SHAPE = Block.createCuboidShape(6.5D, 0.0D, 6.5D, 9.5D, 24.0D, 9.5D);

    private static final Map<UUID, Selection> SELECTED = new HashMap<>();

    private static final Map<UUID, Selection> UNBIND_SELECTED = new HashMap<>();

    private record Selection(RegistryKey<World> dimension, BlockPos pos) {
    }

    public RopeFenceBlock() {
        super(AbstractBlock.Settings.create()
                .mapColor(MapColor.IRON_GRAY)
                .strength(1.0F)
                .sounds(BlockSoundGroup.METAL)
                .nonOpaque());
        setDefaultState(getDefaultState().with(ROTATION, 0));
    }

    @Override
    protected void appendProperties(final StateManager.Builder<Block, BlockState> builder) {
        builder.add(ROTATION);
    }

    @Override
    public BlockState getPlacementState(final ItemPlacementContext ctx) {
        final int rotation = Math.floorMod(Math.round(ctx.getPlayerYaw() / 45.0F), 8);
        return getDefaultState().with(ROTATION, rotation);
    }

    @Override
    public VoxelShape getOutlineShape(final BlockState state, final BlockView world, final BlockPos pos,
                                      final ShapeContext context) {
        return SHAPE;
    }

    @Override
    public VoxelShape getCollisionShape(final BlockState state, final BlockView world, final BlockPos pos,
                                        final ShapeContext context) {
        return COLLISION_SHAPE;
    }

    @Override
    public VoxelShape getCullingShape(final BlockState state, final BlockView world, final BlockPos pos) {
        return VoxelShapes.empty();
    }

    @Override
    public BlockEntity createBlockEntity(final BlockPos pos, final BlockState state) {
        return new RopeFenceBlockEntity(pos, state == null ? getDefaultState() : state);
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
        if (player.isSneaking()) {

            if (player instanceof ServerPlayerEntity serverPlayer) {
                RopeFenceNet.open(serverPlayer);
            }
            return ActionResult.SUCCESS;
        }
        final UUID id = player.getUuid();
        final RegistryKey<World> dimension = world.getRegistryKey();
        final Selection selected = SELECTED.get(id);

        if (selected != null && selected.dimension().equals(dimension) && selected.pos().equals(pos)) {
            SELECTED.remove(id);
            player.sendMessage(Text.translatable("message.mtrlte.rope_fence.cancelled"), true);
            return ActionResult.SUCCESS;
        }

        if (selected != null && selected.dimension().equals(dimension)
                && world.getBlockState(selected.pos()).isOf(this)
                && world.getBlockEntity(selected.pos()) instanceof RopeFenceBlockEntity peer
                && world.getBlockEntity(pos) instanceof RopeFenceBlockEntity self) {
            SELECTED.remove(id);

            if (self.hasLink(selected.pos())) {
                self.removeLink(selected.pos());
                peer.removeLink(pos);
            }

            final RopeConfig snapshot = player instanceof ServerPlayerEntity serverPlayer
                    ? RopeConfigState.get(serverPlayer.getServer()).get(serverPlayer.getUuid())
                    : new RopeConfig();
            self.addLink(selected.pos(), snapshot);
            peer.addLink(pos, snapshot);
            self.markLinksChanged();
            peer.markLinksChanged();
            player.sendMessage(Text.translatable("message.mtrlte.rope_fence.linked"), true);
            return ActionResult.SUCCESS;
        }

        SELECTED.put(id, new Selection(dimension, pos.toImmutable()));
        player.sendMessage(Text.translatable("message.mtrlte.rope_fence.selected"), true);
        return ActionResult.SUCCESS;
    }

    public static void handleUnbindClick(final ServerPlayerEntity player, final World world, final BlockPos pos) {
        if (player == null || world == null || pos == null) {
            return;
        }
        final UUID id = player.getUuid();
        final RegistryKey<World> dimension = world.getRegistryKey();
        final Selection selected = UNBIND_SELECTED.get(id);

        if (selected != null && selected.dimension().equals(dimension) && selected.pos().equals(pos)) {
            UNBIND_SELECTED.remove(id);
            player.sendMessage(Text.translatable("message.mtrlte.rope_fence.unbind_cancelled"), true);
            return;
        }

        if (selected != null && selected.dimension().equals(dimension)
                && world.getBlockState(selected.pos()).getBlock() instanceof RopeFenceBlock
                && world.getBlockEntity(pos) instanceof RopeFenceBlockEntity self
                && world.getBlockEntity(selected.pos()) instanceof RopeFenceBlockEntity peer) {
            UNBIND_SELECTED.remove(id);
            if (!self.hasLink(selected.pos()) || !peer.hasLink(pos)) {
                player.sendMessage(Text.translatable("message.mtrlte.rope_fence.unbind_not_linked"), true);
                return;
            }
            self.removeLink(selected.pos());
            peer.removeLink(pos);
            self.markLinksChanged();
            peer.markLinksChanged();
            player.sendMessage(Text.translatable("message.mtrlte.rope_fence.unbind_done"), true);
            return;
        }

        UNBIND_SELECTED.put(id, new Selection(dimension, pos.toImmutable()));
        player.sendMessage(Text.translatable("message.mtrlte.rope_fence.unbind_selected"), true);
    }

    @Override
    public void onStateReplaced(final BlockState state, final World world, final BlockPos pos,
                                final BlockState newState, final boolean moved) {

        if (!state.isOf(newState.getBlock())) {

            if (!world.isClient) {
                RopeSegmentManager.onNodeRemoved(world, pos);
                if (world.getBlockEntity(pos) instanceof RopeFenceBlockEntity self) {
                    self.unlinkAll(world);
                }
            }
        }
        super.onStateReplaced(state, world, pos, newState, moved);
    }

    public static int rotationOf(final BlockState state) {
        return state.contains(ROTATION) ? state.get(ROTATION) : 0;
    }

    public static Vec3d connectorPoint(final BlockPos pos, final int rotation, final int index) {
        final double[] center = CONNECTOR_CENTERS[index & 3];
        final double dx = center[0] - 8.0D;
        final double dz = center[1] - 8.0D;
        final double angle = Math.toRadians((rotation & 7) * 45.0D);
        final double cos = Math.cos(angle);
        final double sin = Math.sin(angle);
        final double rx = dx * cos - dz * sin;
        final double rz = dx * sin + dz * cos;
        return new Vec3d(pos.getX() + (8.0D + rx) / 16.0D,
                pos.getY() + CONNECTOR_Y / 16.0D,
                pos.getZ() + (8.0D + rz) / 16.0D);
    }

    public static int[] shortestPair(final BlockPos a, final int rotationA,
                                     final BlockPos b, final int rotationB) {
        int bestA = 0;
        int bestB = 0;
        double best = Double.MAX_VALUE;
        for (int i = 0; i < 4; i++) {
            final Vec3d pa = connectorPoint(a, rotationA, i);
            for (int j = 0; j < 4; j++) {
                final double distance = pa.squaredDistanceTo(connectorPoint(b, rotationB, j));
                if (distance < best) {
                    best = distance;
                    bestA = i;
                    bestB = j;
                }
            }
        }
        return new int[]{bestA, bestB};
    }
}
