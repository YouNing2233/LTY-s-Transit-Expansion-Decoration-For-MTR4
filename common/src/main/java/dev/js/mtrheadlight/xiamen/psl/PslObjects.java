
package dev.js.mtrheadlight.xiamen.psl;

import dev.architectury.networking.NetworkManager;
import dev.architectury.event.events.client.ClientTickEvent;
import dev.js.mtrheadlight.LteLog;
import dev.js.mtrheadlight.xiamen.XiamenObjects;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.MapColor;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.util.Identifier;

public final class PslObjects {

    public static final String NAMESPACE = "mtrlte";
    public static final Identifier ID = new Identifier(NAMESPACE, "xiamen_psl");

    private static boolean registered;
    private static boolean clientRegistered;

    private static PslBlock block;
    private static BlockEntityType<PslBlockEntity> entityType;

    private PslObjects() {
    }

    public static PslBlock block() {
        return block;
    }

    public static BlockEntityType<PslBlockEntity> entityType() {
        return entityType;
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;

        block = Registry.register(Registries.BLOCK, ID, new PslBlock(AbstractBlock.Settings.create()
                .mapColor(MapColor.IRON_GRAY)
                .strength(2.0F, 6.0F)
                .nonOpaque()
                .sounds(BlockSoundGroup.METAL)));
        final Item item = Registry.register(Registries.ITEM, ID, new BlockItem(block, new Item.Settings()));
        entityType = Registry.register(Registries.BLOCK_ENTITY_TYPE, ID,
                FabricBlockEntityTypeBuilder.create(PslBlockEntity::new, block).build());

        try {
            ItemGroupEvents.modifyEntriesEvent(RegistryKey.of(RegistryKeys.ITEM_GROUP,
                            XiamenObjects.CORE_TAB_ID))
                    .register(entries -> entries.add(item));
        } catch (final Throwable t) {
            LteLog.LOGGER.warn("[lte] psl could not be added to the Xiamen tab", t);
        }

        PslNet.register();
        LteLog.LOGGER.info("[lte] xiamen psl: {}", ID);
    }

    private static int clientReapply;

    public static void registerClient() {

        try {
            ClientTickEvent.CLIENT_POST.register(client -> {
                if (client.world == null || ++clientReapply % 10 != 0) {
                    return;
                }
                PslDoorOverride.entries(client.world).forEach((key, open) -> {
                    final net.minecraft.util.math.BlockPos pos = net.minecraft.util.math.BlockPos.fromLong(key);
                    PslAdapters.apply(client.world, pos, open);
                    PslAdapters.applyMetropolis(client.world, pos, open);
                });
            });
        } catch (final Throwable t) {
            LteLog.LOGGER.warn("[lte] psl client reapply unavailable", t);
        }

        try {
            NetworkManager.registerReceiver(NetworkManager.Side.S2C, PslNet.CHANNEL_DOORS, (buf, context) -> {
                final net.minecraft.client.MinecraftClient client = net.minecraft.client.MinecraftClient.getInstance();
                        final int count = buf.readVarInt();
                        final java.util.List<net.minecraft.util.math.BlockPos> positions = new java.util.ArrayList<>();
                        final java.util.List<Boolean> states = new java.util.ArrayList<>();
                        for (int i = 0; i < count; i++) {
                            positions.add(buf.readBlockPos());
                            states.add(buf.readBoolean());
                        }
                        context.queue(() -> {
                            final net.minecraft.client.world.ClientWorld world =
                                    net.minecraft.client.MinecraftClient.getInstance().world;
                            if (world == null) {
                                return;
                            }
                            PslDoorOverride.clearOverrides(world);
                            for (int i = 0; i < positions.size(); i++) {
                                PslDoorOverride.put(world, positions.get(i), states.get(i));

                                PslAdapters.apply(world, positions.get(i), states.get(i));
                            }
                        });
                    });
        } catch (final Throwable t) {
            LteLog.LOGGER.warn("[lte] psl door override channel unavailable", t);
        }

        if (clientRegistered) {
            return;
        }
        clientRegistered = true;
        try {
            NetworkManager.registerReceiver(NetworkManager.Side.S2C, PslNet.CHANNEL_OPEN, (buf, context) -> {
                final net.minecraft.client.MinecraftClient client = net.minecraft.client.MinecraftClient.getInstance();
                        final var pos = buf.readBlockPos();
                        final boolean isolated = buf.readBoolean();
                        final long platformId = buf.readLong();
                        final boolean desiredOpen = buf.readBoolean();
                        final int count = buf.readVarInt();
                        final long[] ids = new long[count];
                        final String[] names = new String[count];
                        for (int i = 0; i < count; i++) {
                            ids[i] = buf.readLong();
                            names[i] = buf.readString(96);
                        }
                        context.queue(() -> MinecraftClient.getInstance().setScreen(
                                new PslScreen(pos, isolated, platformId, desiredOpen, ids, names)));
                    });
        } catch (final Throwable t) {
            LteLog.LOGGER.warn("[lte] psl panel unavailable on the client", t);
        }
    }
}
