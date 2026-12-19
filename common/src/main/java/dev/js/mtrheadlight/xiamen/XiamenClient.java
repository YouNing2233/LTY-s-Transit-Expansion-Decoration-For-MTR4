
package dev.js.mtrheadlight.xiamen;

import dev.js.mtrheadlight.LteLog;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;

public final class XiamenClient implements ClientModInitializer {

    @Override
    @SuppressWarnings("unchecked")
    public void onInitializeClient() {

        try {

            @SuppressWarnings({"unchecked", "rawtypes"})
            final BlockEntityRendererFactory<XiamenPsdBlocks.TileEntityXiamenPSDDoor> doorRendererFactory =
                    (BlockEntityRendererFactory) RenderPsdDoor::new;
            BlockEntityRendererRegistry.register(XiamenObjects.psdDoorEntityType(), doorRendererFactory);
            LteLog.LOGGER.info("[lte] xiamen door renderer registered: {}", RenderPsdDoor.class.getName());
        } catch (Throwable t) {
            LteLog.LOGGER.error("[lte] could not register the xiamen door renderer", t);
        }

        try {
            BlockEntityRendererRegistry.register(XiamenObjects.psdTopEntityType(), context ->
                    (BlockEntityRenderer<XiamenPsdBlocks.TileEntityXiamenPSDTop>) (Object)
                            new XiamenPsdTopRenderer(
                                    new org.mtr.mapping.mapper.BlockEntityRenderer.Argument(context)));
        } catch (Throwable t) {
            LteLog.LOGGER.error("[lte] could not register the xiamen psd top renderer", t);
        }

        try {
            @SuppressWarnings({"unchecked", "rawtypes"})
            final BlockEntityRendererFactory<XiamenPsdBlocks.TileEntityXiamenAPGDoor> apgDoorRendererFactory =
                    (BlockEntityRendererFactory) RenderPsdApgDoor::new;
            BlockEntityRendererRegistry.register(XiamenObjects.apgDoorEntityType(), apgDoorRendererFactory);
            LteLog.LOGGER.info("[lte] xiamen apg door renderer registered: {}", RenderPsdApgDoor.class.getName());
        } catch (Throwable t) {
            LteLog.LOGGER.error("[lte] could not register the xiamen apg door renderer", t);
        }

        try {
            BlockEntityRendererRegistry.register(XiamenObjects.apgGlassEntityType(), context ->
                    (BlockEntityRenderer<XiamenPsdBlocks.TileEntityXiamenAPGGlass>) (Object)
                            new XiamenApgGlassRenderer(
                                    new org.mtr.mapping.mapper.BlockEntityRenderer.Argument(context)));
            LteLog.LOGGER.info("[lte] xiamen apg glass route map renderer registered: {}",
                    XiamenApgGlassRenderer.class.getName());
        } catch (Throwable t) {
            LteLog.LOGGER.error("[lte] could not register the xiamen apg glass renderer", t);
        }

        for (XiamenLine line : XiamenLine.values()) {
            final XiamenObjects.LineSet set = XiamenObjects.set(line);
            put(set.door, line + " psd door");
            put(set.glass, line + " psd glass");
            put(set.end, line + " psd end");
            put(set.top, line + " psd top");
            put(set.apgDoor, line + " apg door");
            put(set.apgGlass, line + " apg glass");
            put(set.apgEnd, line + " apg end");
        }
        put(XiamenObjects.logo(), "logo");

        if (XiamenObjects.plainApgGlass() != null) {
            put(XiamenObjects.plainApgGlass(), "shenzhen apg glass plain");
        }

        for (dev.js.mtrheadlight.xiamen.sign.StationSignObjects.Entry entry
                : dev.js.mtrheadlight.xiamen.sign.StationSignObjects.entries()) {
            put(entry.block(), "station sign " + entry.id());
        }

        for (dev.js.mtrheadlight.xiamen.sign.WallSignObjects.Entry entry
                : dev.js.mtrheadlight.xiamen.sign.WallSignObjects.entries()) {
            put(entry.block(), "wall sign " + entry.id());
        }

        dev.js.mtrheadlight.xiamen.ticket.XiamenTicketGateClient.register();

        dev.js.mtrheadlight.xiamen.eyecandy.EyecandyClient.register();

        dev.js.mtrheadlight.clock.ClockClient.register();

        try {
            dev.js.mtrheadlight.xiamen.sz.ShenzhenRouteCache.registerClientEvents();
        } catch (Throwable t) {
            LteLog.LOGGER.warn("[lte] could not hook the shenzhen route cache lifecycle", t);
        }
    }

    private static void put(net.minecraft.block.Block block, String what) {
        try {
            BlockRenderLayerMap.INSTANCE.putBlock(block, RenderLayer.getCutout());
        } catch (Throwable t) {
            LteLog.LOGGER.warn("[lte] could not set the cutout layer for the xiamen {} block", what, t);
        }
    }
}
