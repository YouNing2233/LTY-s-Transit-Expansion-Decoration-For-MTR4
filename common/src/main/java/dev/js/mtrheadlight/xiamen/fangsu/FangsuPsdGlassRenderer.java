
package dev.js.mtrheadlight.xiamen.fangsu;

import dev.js.mtrheadlight.platform.MtrBlockEntities;

import dev.js.mtrheadlight.client.RenderDistance;
import java.util.List;
import java.util.Map;

import dev.js.mtrheadlight.rawmodel.RawMesh;
import net.minecraft.block.BlockState;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.world.World;

public class FangsuPsdGlassRenderer implements BlockEntityRenderer<FangsuPsdGlassBlock.FangsuPsdGlassEntity> {

    @Override
    public boolean rendersOutsideBoundingBox(final FangsuPsdGlassBlock.FangsuPsdGlassEntity entity) {
        return true;
    }

    @Override
    public int getRenderDistance() {
        return RenderDistance.blocks();
    }

    @Override
    public boolean isInRenderDistance(final FangsuPsdGlassBlock.FangsuPsdGlassEntity entity, final net.minecraft.util.math.Vec3d cameraPos) {
        return RenderDistance.inRange(entity, cameraPos);
    }

    public FangsuPsdGlassRenderer(final BlockEntityRendererFactory.Context context) {
    }

    @Override
    public void render(final FangsuPsdGlassBlock.FangsuPsdGlassEntity entity, final float tickDelta,
                       final MatrixStack matrices, final VertexConsumerProvider vertexConsumers,
                       final int light, final int overlay) {
        final World world = MtrBlockEntities.world(entity);
        final BlockState state = world != null ? world.getBlockState(MtrBlockEntities.pos(entity)) : MtrBlockEntities.state(entity);
        if (!(state.getBlock() instanceof FangsuPsdGlassBlock block)) {
            return;
        }
        final FangsuPsdGlassDef def = block.def();
        final Map<String, List<RawMesh>> meshes = FangsuPsdBlocks.meshes(def);

        final List<RawMesh> left = meshes.get(def.leftForm(block.leftFormOf(state)).group());
        final List<RawMesh> right = meshes.get(def.rightForm(block.rightFormOf(state)).group());
        if (left == null && right == null) {
            return;
        }

        final Direction facing = FangsuPsdDraw.facingOf(state);
        matrices.push();
        try {
            if (facing != Direction.NORTH) {
                matrices.translate(0.5F, 0.0F, 0.5F);
                matrices.multiply(RotationAxis.NEGATIVE_Y.rotationDegrees(degreesOf(facing)));
                matrices.translate(-0.5F, 0.0F, -0.5F);
            }
            FangsuPsdDraw.drawGroup(matrices, vertexConsumers, left, light, overlay);
            FangsuPsdDraw.drawGroup(matrices, vertexConsumers, right, light, overlay);
        } finally {
            matrices.pop();
        }
    }

    private static float degreesOf(final Direction facing) {
        return switch (facing) {
            case EAST -> 90.0F;
            case SOUTH -> 180.0F;
            case WEST -> 270.0F;
            default -> 0.0F;
        };
    }
}
