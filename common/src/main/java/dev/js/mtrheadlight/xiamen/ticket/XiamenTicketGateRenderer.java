
package dev.js.mtrheadlight.xiamen.ticket;

import dev.js.mtrheadlight.platform.MtrBlockEntities;

import dev.js.mtrheadlight.client.RenderDistance;
import dev.js.mtrheadlight.rawmodel.RawMesh;
import dev.js.mtrheadlight.rawmodel.RawModelJson;
import dev.js.mtrheadlight.rawmodel.RawModelRenderer;
import org.mtr.mod.block.BlockTicketBarrier;
import org.mtr.mod.data.TicketSystem;
import net.minecraft.block.BlockState;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.state.property.Property;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.world.World;

public class XiamenTicketGateRenderer implements BlockEntityRenderer<XiamenTicketGateBlockEntity> {

    @Override
    public boolean rendersOutsideBoundingBox(final XiamenTicketGateBlockEntity entity) {
        return true;
    }

    @Override
    public int getRenderDistance() {
        return RenderDistance.blocks();
    }

    @Override
    public boolean isInRenderDistance(final XiamenTicketGateBlockEntity entity, final net.minecraft.util.math.Vec3d cameraPos) {
        return RenderDistance.inRange(entity, cameraPos);
    }

    public XiamenTicketGateRenderer(final BlockEntityRendererFactory.Context context) {
    }

    @Override
    public void render(final XiamenTicketGateBlockEntity entity, final float tickDelta,
                       final MatrixStack matrices, final VertexConsumerProvider vertexConsumers,
                       final int light, final int overlay) {
        final World world = MtrBlockEntities.world(entity);
        final BlockState state = world != null ? world.getBlockState(MtrBlockEntities.pos(entity)) : MtrBlockEntities.state(entity);

        final String modelName;
        final boolean side;
        if (state.getBlock() instanceof XiamenTicketGate gate) {
            final org.mtr.mapping.holder.BlockState mappedState = new org.mtr.mapping.holder.BlockState(state);
            final TicketSystem.EnumTicketBarrierOpen openValue = org.mtr.mod.block.IBlock.getStatePropertySafe(
                    mappedState, new org.mtr.mapping.holder.Property<>(BlockTicketBarrier.OPEN.data));
            final boolean open = openValue == TicketSystem.EnumTicketBarrierOpen.OPEN
                    || openValue == TicketSystem.EnumTicketBarrierOpen.OPEN_CONCESSIONARY;
            modelName = gate.rawModel() + (open ? "_open" : "_closed");
            side = false;
        } else if (state.getBlock() instanceof XiamenTicketGateSide sideBlock) {
            modelName = sideBlock.rawModel();
            side = true;
        } else {
            return;
        }

        final RawMesh mesh = RawModelJson.get(RawModelJson.id(modelName));
        if (mesh == null) {
            return;
        }

        final VertexConsumer consumer = vertexConsumers.getBuffer(RawModelRenderer.cutoutLayer(mesh));

        matrices.push();

        matrices.translate(0.5D, 0.0D, 0.5D);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-rotationOf(state)));
        matrices.translate(-0.5D, 0.0D, -0.5D);
        if (side) {

            matrices.translate(1.0D, 0.0D, 0.0D);
        }
        RawModelRenderer.render(matrices, consumer, mesh, light, overlay);
        matrices.pop();
    }

    private static int rotationOf(final BlockState state) {
        final Property<Direction> facing = net.minecraft.block.HorizontalFacingBlock.FACING;
        if (!state.contains(facing)) {
            return 0;
        }
        return (int) state.get(facing).getOpposite().asRotation();
    }
}
