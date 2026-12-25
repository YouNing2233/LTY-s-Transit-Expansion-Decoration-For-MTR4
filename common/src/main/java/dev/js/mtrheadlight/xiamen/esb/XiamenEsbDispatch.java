
package dev.js.mtrheadlight.xiamen.esb;

import dev.js.mtrheadlight.LteLog;
import net.minecraft.block.Block;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class XiamenEsbDispatch {

    public static final int ALARM_PERIOD_TICKS = 60;

    private static final int BUTTON_SCAN_RADIUS = 48;

    private static final int BUTTON_SCAN_VERTICAL = 12;

    private static final int BUTTON_SCAN_BUDGET = 400_000;

    private static int tickCounter;

    private XiamenEsbDispatch() {
    }

    public static boolean isEngaged(final ServerWorld world, final BlockPos pos) {
        final MinecraftServer server = world.getServer();
        if (server == null) {
            return false;
        }
        return XiamenEsbState.get(server).findByButton(world.getRegistryKey(), pos) != null;
    }

    public static void toggle(final ServerPlayerEntity player, final ServerWorld world, final BlockPos pos,
                              final long platformId, final String stationName, final String platformName,
                              final String routes) {
        final MinecraftServer server = world.getServer();
        if (server == null || player == null) {
            return;
        }
        if (!dev.js.mtrheadlight.dashboard.DashboardRules.canEsb(server, player)) {
            player.sendMessage(Text.literal("§c您没有权限操作紧急停车按钮"), false);
            return;
        }
        final XiamenEsbState state = XiamenEsbState.get(server);
        final RegistryKey<World> dimension = world.getRegistryKey();

        XiamenEsbState.Engagement engaged = state.findByButton(dimension, pos);
        if (engaged == null && platformId != 0L) {
            engaged = state.find(dimension, platformId);
        }
        if (engaged != null) {
            release(player, world, engaged);
            return;
        }

        if (platformId == 0L) {
            player.sendMessage(Text.literal("§c未绑定MTR站台"), false);
            return;
        }

        final XiamenEsbState.Engagement created = new XiamenEsbState.Engagement(dimension, platformId);
        created.stationName = stationName == null ? "" : stationName;
        created.platformName = platformName == null ? "" : platformName;
        created.by = player.getUuid();
        created.byName = player.getName().getString();
        created.dispatchUnsupported = false;
        created.buttons.addAll(discoverButtons(world, pos));
        created.buttons.add(pos);
        state.put(created);

        XiamenEsbNet.engaged(server, created.dimension, created.platformId,
                alertText(created.stationName, created.platformName, routes));
        LteLog.LOGGER.info("[lte] esb engaged at {} {} platform={} ({} button(s))",
                dimension.getValue(), pos, Long.valueOf(created.platformId),
                Integer.valueOf(created.buttons.size()));
    }

    public static void onBlockRemoved(final ServerWorld world, final BlockPos pos,
                                      final ServerPlayerEntity player) {
        final MinecraftServer server = world.getServer();
        if (server == null) {
            return;
        }
        final XiamenEsbState state = XiamenEsbState.get(server);
        final RegistryKey<World> dimension = world.getRegistryKey();

        final XiamenEsbState.Engagement engaged = state.findByButton(dimension, pos);
        if (engaged == null) {
            return;
        }
        engaged.buttons.remove(pos);
        state.touch();
        if (!engaged.buttons.isEmpty()) {
            LteLog.LOGGER.info("[lte] esb: button removed at {}; {} button(s) left on platform {}, still engaged",
                    pos, Integer.valueOf(engaged.buttons.size()), Long.valueOf(engaged.platformId));
            return;
        }
        if (player == null) {
            state.remove(engaged);
            XiamenEsbNet.cleared(server, engaged.dimension, engaged.platformId);
            LteLog.LOGGER.warn("[lte] esb: last button removed without a player");
            return;
        }
        release(player, world, engaged);
    }

    public static void tick(final MinecraftServer server) {
        final XiamenEsbState state = XiamenEsbState.get(server);
        if (state.isEmpty()) {
            return;
        }
        tickCounter++;
        if (tickCounter % ALARM_PERIOD_TICKS != 0) {
            return;
        }
        final List<XiamenEsbState.Engagement> all = new ArrayList<>(state.all());
        for (final XiamenEsbState.Engagement engagement : all) {
            final ServerWorld world = server.getWorld(engagement.dimension);
            if (world == null) {
                continue;
            }
            for (final BlockPos pos : engagement.buttons) {
                if (world.isChunkLoaded(pos.getX() >> 4, pos.getZ() >> 4)
                        && XiamenEsbObjects.isButton(world.getBlockState(pos).getBlock())) {
                    world.playSound(null, pos, XiamenEmergencyButton.bell(),
                            SoundCategory.BLOCKS, 1.4F, 1.0F);
                }
            }
        }
    }

    private static void release(final ServerPlayerEntity player, final ServerWorld world,
                                final XiamenEsbState.Engagement engagement) {
        final MinecraftServer server = world.getServer();
        if (server == null) {
            return;
        }
        final XiamenEsbState state = XiamenEsbState.get(server);
        state.remove(engagement);
        XiamenEsbNet.cleared(server, engagement.dimension, engagement.platformId);
        LteLog.LOGGER.info("[lte] esb released at {} platform={} by {}",
                world.getRegistryKey().getValue(), Long.valueOf(engagement.platformId),
                player == null ? "?" : player.getName().getString());
    }

    private static Set<BlockPos> discoverButtons(final ServerWorld world, final BlockPos seed) {
        final Set<BlockPos> found = new LinkedHashSet<>();
        found.add(seed.toImmutable());
        if (XiamenEsbObjects.block() == null && XiamenEsbObjects.line1Block() == null) {
            return found;
        }
        final int minX = seed.getX() - BUTTON_SCAN_RADIUS;
        final int maxX = seed.getX() + BUTTON_SCAN_RADIUS;
        final int minZ = seed.getZ() - BUTTON_SCAN_RADIUS;
        final int maxZ = seed.getZ() + BUTTON_SCAN_RADIUS;
        int minY = seed.getY() - BUTTON_SCAN_VERTICAL;
        int maxY = seed.getY() + BUTTON_SCAN_VERTICAL;
        minY = Math.max(world.getBottomY(), minY);
        maxY = Math.min(world.getTopY() - 1, maxY);

        int budget = BUTTON_SCAN_BUDGET;
        for (int x = minX; x <= maxX; x += 16) {
            for (int z = minZ; z <= maxZ; z += 16) {
                if (!world.isChunkLoaded(x >> 4, z >> 4)) {
                    continue;
                }
                final int xEnd = Math.min(x + 15, maxX);
                final int zEnd = Math.min(z + 15, maxZ);
                for (int bx = x; bx <= xEnd; bx++) {
                    for (int bz = z; bz <= zEnd; bz++) {
                        for (int by = minY; by <= maxY; by++) {
                            if (--budget <= 0) {
                                LteLog.LOGGER.warn("[lte] esb: button scan hit the budget; other ESB buttons may be missed");
                                return found;
                            }
                            final BlockPos candidate = new BlockPos(bx, by, bz);
                            final Block block = world.getBlockState(candidate).getBlock();
                            if (XiamenEsbObjects.isButton(block)) {
                                found.add(candidate);
                            }
                        }
                    }
                }
            }
        }
        return found;
    }

    private static String alertText(final String stationName, final String platformName, final String routes) {
        return "【" + locationLabel(stationName, platformName) + "】已实施紧急停车，受影响线路："
                + (routes == null || routes.isBlank() ? "暂无" : routes) + "，等待手动恢复";
    }

    private static String locationLabel(final String stationName, final String platformName) {
        final String station = stationName == null ? "" : stationName;
        final String platform = platformName == null ? "" : platformName;
        if (platform.isBlank() || platform.equals(station)) {
            return station;
        }
        return station + platform;
    }

    public static String rebuildAlertText(final MinecraftServer server, final XiamenEsbState.Engagement engagement) {
        if (engagement == null) {
            return "";
        }
        return alertText(engagement.stationName, engagement.platformName, "暂无");
    }

    public static boolean isAnyEngaged(@Nullable final MinecraftServer server) {
        return server != null && !XiamenEsbState.get(server).isEmpty();
    }
}
