package dev.js.mtrheadlight.railing;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.BlockState;
import net.minecraft.block.MapColor;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.piston.PistonBehavior;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;

public class RopeSegmentBlock extends Block implements BlockEntityProvider {

    public RopeSegmentBlock() {
        super(AbstractBlock.Settings.create()
                .mapColor(MapColor.CLEAR)
                .strength(-1.0F, 3600000.0F)
                .sounds(BlockSoundGroup.METAL)
                .dropsNothing()
                .noBlockBreakParticles()
                .nonOpaque()
                .pistonBehavior(PistonBehavior.BLOCK)

                .suffocates((state, world, pos) -> false)
                .blockVision((state, world, pos) -> false));
    }

    private static VoxelShape collisionAt(final BlockView world, final BlockPos pos) {
        if (world != null && pos != null && world.getBlockEntity(pos) instanceof RopeSegmentBlockEntity be) {
            return be.collisionShape();
        }
        return VoxelShapes.empty();
    }

    private static VoxelShape shapeAt(final BlockView world, final BlockPos pos) {
        if (world != null && pos != null && world.getBlockEntity(pos) instanceof RopeSegmentBlockEntity be) {
            return be.shape();
        }
        return VoxelShapes.empty();
    }

    @Override
    public VoxelShape getCollisionShape(final BlockState state, final BlockView world, final BlockPos pos,
                                        final ShapeContext context) {
        return collisionAt(world, pos);
    }

    @Override
    public VoxelShape getOutlineShape(final BlockState state, final BlockView world, final BlockPos pos,
                                      final ShapeContext context) {
        return shapeAt(world, pos);
    }

    @Override
    public VoxelShape getCullingShape(final BlockState state, final BlockView world, final BlockPos pos) {
        return VoxelShapes.empty();
    }

    @Override
    public BlockEntity createBlockEntity(final BlockPos pos, final BlockState state) {
        return new RopeSegmentBlockEntity(pos, state == null ? getDefaultState() : state);
    }
}
