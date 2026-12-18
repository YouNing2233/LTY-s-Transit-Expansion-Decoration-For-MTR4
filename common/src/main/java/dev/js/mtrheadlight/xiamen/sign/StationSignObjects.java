
package dev.js.mtrheadlight.xiamen.sign;

import java.util.ArrayList;
import java.util.List;

import dev.js.mtrheadlight.LteLog;
import dev.js.mtrheadlight.xiamen.XiamenObjects;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.MapColor;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.util.Identifier;

public final class StationSignObjects {

    public static final String NAMESPACE = XiamenObjects.NAMESPACE;

    public record Entry(String id, boolean wallMounted, String texture, StationSignBlock block, Item item) {
    }

    private static final List<Entry> ENTRIES = new ArrayList<>();

    private static boolean registered;

    private StationSignObjects() {
    }

    public static List<StationSignBlock> blocks() {
        final List<StationSignBlock> out = new ArrayList<>(ENTRIES.size());
        for (final Entry entry : ENTRIES) {
            out.add(entry.block());
        }
        return out;
    }

    public static List<Entry> entries() {
        return ENTRIES;
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;

        final Entry wallXiamen = add("station_sign_wall_xiamen", true, "xiamen");
        final Entry poleXiamen = add("station_sign_pole_xiamen", false, "xiamen");
        final Entry wallJiaomei = add("station_sign_wall_jiaomei", true, "jiaomei");
        final Entry poleJiaomei = add("station_sign_pole_jiaomei", false, "jiaomei");

        try {
            ItemGroupEvents.modifyEntriesEvent(RegistryKey.of(RegistryKeys.ITEM_GROUP, XiamenObjects.CORE_TAB_ID))
                    .register(entries -> {
                        entries.add(wallXiamen.item());
                        entries.add(poleXiamen.item());
                        entries.add(wallJiaomei.item());
                        entries.add(poleJiaomei.item());
                    });
        } catch (Throwable t) {
            LteLog.LOGGER.warn("[lte] station sign: could not add the creative tab entries", t);
        }

        for (final Entry entry : ENTRIES) {
            LteLog.LOGGER.info("[lte] station sign: {} (wall={}, texture={})",
                    entry.id(), entry.wallMounted(), entry.texture());
        }
    }

    private static Entry add(final String id, final boolean wallMounted, final String texture) {
        final Identifier identifier = new Identifier(NAMESPACE, id);
        final StationSignBlock block = new StationSignBlock(AbstractBlock.Settings.create()
                .mapColor(MapColor.IRON_GRAY)
                .requiresTool()
                .strength(2.0F)
                .sounds(BlockSoundGroup.METAL)

                .luminance(state -> 15)
                .nonOpaque(), wallMounted);
        Registry.register(Registries.BLOCK, identifier, block);
        final Item item = Registry.register(Registries.ITEM, identifier,
                new BlockItem(block, new Item.Settings()));
        final Entry entry = new Entry(id, wallMounted, texture, block, item);
        ENTRIES.add(entry);
        return entry;
    }
}
