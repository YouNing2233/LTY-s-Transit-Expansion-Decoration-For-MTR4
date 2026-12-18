
package dev.js.mtrheadlight.xiamen;

import dev.js.mtrheadlight.client.RenderDistance;

import mtr.block.BlockPSDAPGDoorBase;
import mtr.render.RenderPSDAPGDoor;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;

public class RenderPsdDoor extends RenderPSDAPGDoor<BlockPSDAPGDoorBase.TileEntityPSDAPGDoorBase>
        implements IXiamenTextureNamespace {

    @Override
    public boolean rendersOutsideBoundingBox(final BlockPSDAPGDoorBase.TileEntityPSDAPGDoorBase entity) {
        return true;
    }

    @Override
    public int getRenderDistance() {
        return RenderDistance.blocks();
    }

    @Override
    public boolean isInRenderDistance(final BlockPSDAPGDoorBase.TileEntityPSDAPGDoorBase entity, final net.minecraft.util.math.Vec3d cameraPos) {
        return RenderDistance.inRange(entity, cameraPos);
    }

    private static final int TYPE = 0;

    public RenderPsdDoor(BlockEntityRendererFactory.Context context) {

        super(context.getRenderDispatcher(), TYPE);
    }

    @Override
    public String lte$textureNamespace() {
        return XiamenTextures.MOD_NAMESPACE;
    }

    @Override
    public void render(BlockPSDAPGDoorBase.TileEntityPSDAPGDoorBase entity, float tickDelta, MatrixStack matrices,
                       VertexConsumerProvider vertexConsumers, int light, int overlay) {
        final String variant = XiamenObjects.textureVariantOf(entity.getCachedState().getBlock());

        XiamenTextures.withVariant(variant,
                XiamenDoorLights.colorFor(entity.getCachedState().getBlock(), entity.getPos()),
                () -> this.drawInMtr(entity, tickDelta, matrices, vertexConsumers, light, overlay));
    }

    private void drawInMtr(BlockPSDAPGDoorBase.TileEntityPSDAPGDoorBase entity, float tickDelta,
                           MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light, int overlay) {
        super.render(entity, tickDelta, matrices, vertexConsumers, light, overlay);
    }
}
