
package dev.js.mtrheadlight.xiamen.esb;

import dev.architectury.event.events.common.TickEvent;
import dev.js.mtrheadlight.LteLog;
import dev.js.mtrheadlight.platform.CreativeTabs;
import dev.js.mtrheadlight.platform.RegistryCompat;
import dev.js.mtrheadlight.xiamen.XiamenObjects;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.MapColor;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.util.Identifier;

public final class XiamenEsbObjects {

    public static final String NAMESPACE = "mtrlte";
    public static final Identifier ID = new Identifier(NAMESPACE, "xiamen_emergency_button");
    public static final Identifier LINE1_ID = new Identifier(NAMESPACE, "xiamen_line1_emergency_button");
    public static final Identifier HOTLINE_ID = new Identifier(NAMESPACE, "xiamen_emergency_hotline");

    private static boolean registered;
    private static XiamenEmergencyButton block;
    private static XiamenEmergencyButton line1Block;
    private static XiamenEmergencyHotlineBlock hotlineBlock;

    private XiamenEsbObjects() {
    }

    public static XiamenEmergencyButton block() {
        return block;
    }

    public static XiamenEmergencyButton line1Block() {
        return line1Block;
    }

    public static XiamenEmergencyHotlineBlock hotlineBlock() {
        return hotlineBlock;
    }

    public static boolean isButton(final Block candidate) {
        return candidate != null && (candidate == block || candidate == line1Block);
    }

    public static void registerClient() {
        XiamenEsbClient.register();
        try {
            final net.minecraft.client.render.RenderLayer cutout = net.minecraft.client.render.RenderLayer.getCutout();
            if (block != null) {
                dev.architectury.registry.client.rendering.RenderTypeRegistry.register(cutout, block);
            }
            if (line1Block != null) {
                dev.architectury.registry.client.rendering.RenderTypeRegistry.register(cutout, line1Block);
            }
            if (hotlineBlock != null) {
                dev.architectury.registry.client.rendering.RenderTypeRegistry.register(cutout, hotlineBlock);
            }
        } catch (final Throwable t) {
            LteLog.LOGGER.warn("[lte] emergency button cutout layer unavailable", t);
        }
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;

        XiamenEmergencyButton.registerSound();
        XiamenEmergencyHotlineBlock.registerSound();

        XiamenEsbNet.register();

        try {
            TickEvent.SERVER_POST.register(XiamenEsbDispatch::tick);
        } catch (final Throwable t) {
            LteLog.LOGGER.warn("[lte] emergency button alarm ticker unavailable", t);
        }

        block = registerButton(ID, "xiamen emergency button (line 2)");
        line1Block = registerButton(LINE1_ID, "xiamen emergency button (line 1)");
        hotlineBlock = (XiamenEmergencyHotlineBlock) registerBlock(HOTLINE_ID,
                new XiamenEmergencyHotlineBlock(AbstractBlock.Settings
                        .create()
                        .mapColor(MapColor.IRON_GRAY)
                        .strength(1.0F, 3.0F)
                        .nonOpaque()
                        .sounds(BlockSoundGroup.METAL)));
    }

    private static XiamenEmergencyButton registerButton(final Identifier id, final String label) {
        return (XiamenEmergencyButton) registerBlock(id, new XiamenEmergencyButton(AbstractBlock.Settings
                .create()
                .mapColor(MapColor.IRON_GRAY)
                .strength(1.0F, 3.0F)
                .nonOpaque()
                .sounds(BlockSoundGroup.METAL)));
    }

    private static Block registerBlock(final Identifier id, final Block newBlock) {
        final Block registeredBlock = RegistryCompat.register(Registries.BLOCK, id, newBlock);
        final Item item = RegistryCompat.register(Registries.ITEM, id, new BlockItem(registeredBlock, new Item.Settings()));
        try {
            CreativeTabs.modify(XiamenObjects.CORE_TAB_ID, entries -> entries.add(item));
        } catch (final Throwable t) {
            LteLog.LOGGER.warn("[lte] {} could not be added to the Xiamen tab", id, t);
        }
        LteLog.LOGGER.info("[lte] {}: {}", id, registeredBlock);
        return registeredBlock;
    }
}
