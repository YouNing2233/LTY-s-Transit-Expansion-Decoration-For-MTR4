
package dev.js.mtrheadlight.xiamen;

import dev.js.mtrheadlight.platform.MtrBlockEntities;

import dev.js.mtrheadlight.client.RenderDistance;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import org.mtr.mapping.holder.Vector3d;
import org.mtr.mapping.mapper.BlockEntityRenderer;
import org.mtr.mapping.mapper.GraphicsHolder;
import org.mtr.mod.render.RenderPSDAPGDoor;

public class RenderPsdApgDoor extends RenderPSDAPGDoor<XiamenPsdBlocks.TileEntityXiamenAPGDoor>
        implements IXiamenTextureNamespace {

    private static final int TYPE = 2;

    public RenderPsdApgDoor(final BlockEntityRendererFactory.Context context) {
        super(new BlockEntityRenderer.Argument(context), TYPE);
    }

    @Override
    public boolean rendersOutsideBoundingBox2(final XiamenPsdBlocks.TileEntityXiamenAPGDoor entity) {
        return true;
    }

    @Override
    public int getRenderDistance2() {
        return RenderDistance.blocks();
    }

    @Override
    public boolean isInRenderDistance(final XiamenPsdBlocks.TileEntityXiamenAPGDoor entity, final Vector3d cameraPos) {
        return RenderDistance.inRange(entity, cameraPos.data);
    }

    @Override
    public String lte$textureNamespace() {
        return XiamenTextures.MOD_NAMESPACE;
    }

    @Override
    public void render(final XiamenPsdBlocks.TileEntityXiamenAPGDoor entity, final float tickDelta,
                       final GraphicsHolder graphicsHolder, final int light, final int overlay) {
        final net.minecraft.block.BlockState state = entity.getCachedState2().data;
        final String variant = XiamenObjects.textureVariantOf(state.getBlock());
        XiamenTextures.withVariant(variant,
                XiamenDoorLights.colorFor(state.getBlock(), MtrBlockEntities.pos(entity)),
                () -> super.render(entity, tickDelta, graphicsHolder, light, overlay));
    }
}
