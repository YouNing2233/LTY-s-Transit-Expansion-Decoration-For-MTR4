package dev.js.mtrheadlight.dashboard;

import java.util.UUID;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

public final class DashboardRules {

    private DashboardRules() {
    }

    public static Text deniedText() {
        return Text.translatable("message.mtrlte.dashboard.denied");
    }

    public static boolean isOwnerUuid(final DashboardSettings settings, final UUID uuid) {
        return settings != null && uuid != null && uuid.equals(settings.owner());
    }

    public static boolean isIntegratedHost(final MinecraftServer server, final ServerPlayerEntity player) {
        return server != null && player != null && !server.isDedicated()
                && server.isHost(player.getGameProfile());
    }

    public static boolean isOwnerCandidate(final MinecraftServer server, final ServerPlayerEntity player) {
        return isIntegratedHost(server, player) || (player != null && player.hasPermissionLevel(4));
    }

    private static boolean isOwner(final MinecraftServer server, final ServerPlayerEntity player) {
        if (server == null || player == null) {
            return false;
        }
        if (isIntegratedHost(server, player)) {
            return true;
        }
        return isOwnerUuid(DashboardState.get(server).get(), player.getUuid());
    }

    public static boolean canPsl(final MinecraftServer server, final ServerPlayerEntity player) {
        if (server == null || player == null) {
            return true;
        }
        if (isOwner(server, player)) {
            return true;
        }
        return DashboardState.get(server).get().allowed(DashboardScope.PSL, player.getUuid(), true);
    }

    public static boolean canEsb(final MinecraftServer server, final ServerPlayerEntity player) {
        if (server == null || player == null) {
            return true;
        }
        if (isOwner(server, player)) {
            return true;
        }
        final DashboardSettings settings = DashboardState.get(server).get();
        if (settings.esbRequireOp()) {
            return player.hasPermissionLevel(2);
        }
        return settings.allowed(DashboardScope.ESB, player.getUuid(), true);
    }

    public static boolean canEdit(final MinecraftServer server, final ServerPlayerEntity player) {
        if (server == null || player == null) {
            return true;
        }
        if (isOwner(server, player)) {
            return true;
        }
        final DashboardSettings settings = DashboardState.get(server).get();
        final Boolean override = settings.override(DashboardScope.EDIT, player.getUuid());
        if (override != null) {
            return override.booleanValue();
        }
        return player.hasPermissionLevel(4) || !server.isDedicated();
    }

    public static boolean canOpenClient(final net.minecraft.entity.player.PlayerEntity player,
                                        final boolean singleplayer) {
        if (player == null) {
            return true;
        }
        if (singleplayer) {
            return true;
        }
        final DashboardSettings settings = DashboardCache.live();
        if (isOwnerUuid(settings, player.getUuid())) {
            return true;
        }
        final Boolean override = settings.override(DashboardScope.EDIT, player.getUuid());
        if (override != null) {
            return override.booleanValue();
        }
        return player.hasPermissionLevel(4);
    }

    public static boolean shownAllowed(final DashboardSettings settings, final DashboardScope scope,
                                       final UUID uuid, final UUID self, final boolean selfOp4,
                                       final boolean singleplayer) {
        if (isOwnerUuid(settings, uuid)) {
            return true;
        }
        final Boolean override = settings.override(scope, uuid);
        if (override != null) {
            return override.booleanValue();
        }
        return switch (scope) {
            case PSL, ESB -> true;
            case EDIT -> uuid != null && uuid.equals(self) && (selfOp4 || singleplayer);
        };
    }
}
