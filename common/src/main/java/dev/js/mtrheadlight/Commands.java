package dev.js.mtrheadlight;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.js.mtrheadlight.decor.LtedDashboardScreen;
import dev.js.mtrheadlight.xiamen.dep.DepOnWallDebug;
import dev.js.mtrheadlight.xiamen.dep.DepOnWallOrient;
import dev.architectury.event.events.client.ClientCommandRegistrationEvent;
import net.minecraft.text.Text;

public final class Commands {

    private static final String NAME = "mtr_lte";

    private static final String LEGACY_NAME = "externallights";

    private Commands() {
    }

    public static void register() {
        ClientCommandRegistrationEvent.EVENT.register((dispatcher, registryAccess) -> {
            dispatcher.register(root(ClientCommandRegistrationEvent.literal(NAME)));
            dispatcher.register(root(ClientCommandRegistrationEvent.literal(LEGACY_NAME)));
            LteLog.LOGGER.info("[lte] commands registered: /{} dep={{}}", NAME);
        });
    }

    private static LiteralArgumentBuilder<ClientCommandRegistrationEvent.ClientCommandSourceStack> root(
            final LiteralArgumentBuilder<ClientCommandRegistrationEvent.ClientCommandSourceStack> root) {
        return root
                .executes(context -> openDashboard(context.getSource()))

                .then(ClientCommandRegistrationEvent.literal("dep")
                        .executes(context -> depNext(context.getSource()))
                        .then(ClientCommandRegistrationEvent.literal("status")
                                .executes(context -> depStatus(context.getSource())))
                        .then(ClientCommandRegistrationEvent.literal("next")
                                .executes(context -> depNext(context.getSource())))
                        .then(ClientCommandRegistrationEvent.literal("normal")
                                .executes(context -> depSet(context.getSource(), "normal")))
                        .then(ClientCommandRegistrationEvent.literal("mirror")
                                .executes(context -> depSet(context.getSource(), "mirror")))
                        .then(ClientCommandRegistrationEvent.literal("flip")
                                .executes(context -> depSet(context.getSource(), "flip")))
                        .then(ClientCommandRegistrationEvent.literal("rotate")
                                .executes(context -> depSet(context.getSource(), "rotate")))

                        .then(ClientCommandRegistrationEvent.literal("debug")
                                .executes(context -> depDebugStatus(context.getSource()))
                                .then(ClientCommandRegistrationEvent.literal("status")
                                        .executes(context -> depDebugStatus(context.getSource())))
                                .then(ClientCommandRegistrationEvent.literal("on")
                                        .executes(context -> setDepDebug(context.getSource(), true)))
                                .then(ClientCommandRegistrationEvent.literal("off")
                                        .executes(context -> setDepDebug(context.getSource(), false)))
                                .then(ClientCommandRegistrationEvent.argument("state",
                                                StringArgumentType.word())
                                        .suggests((context, builder) -> builder
                                                .suggest("on")
                                                .suggest("off")
                                                .buildFuture())
                                        .executes(context -> setDepDebug(context.getSource(),
                                                "on".equalsIgnoreCase(
                                                        StringArgumentType.getString(context,
                                                                "state"))))))
                        .then(ClientCommandRegistrationEvent.argument("mode", StringArgumentType.word())
                                .suggests((context, builder) -> builder
                                        .suggest("normal")
                                        .suggest("mirror")
                                        .suggest("flip")
                                        .suggest("rotate")
                                        .buildFuture())
                                .executes(context -> depSet(context.getSource(),
                                        StringArgumentType.getString(context, "mode")))));
    }

    private static int openDashboard(final ClientCommandRegistrationEvent.ClientCommandSourceStack source) {
        try {
            final net.minecraft.client.network.ClientPlayerEntity player = source.arch$getPlayer();
            final net.minecraft.client.MinecraftClient client = net.minecraft.client.MinecraftClient.getInstance();
            if (player != null && client != null
                    && !dev.js.mtrheadlight.dashboard.DashboardRules.canOpenClient(player, client.isInSingleplayer())) {
                source.arch$sendSuccess(() -> Text.literal("§c您没有权限打开 LTED 仪表板"), false);
                return 0;
            }
        } catch (final Throwable ignored) {

        }
        LtedDashboardScreen.openAsync(failure -> {
            if (failure == null) {
                source.arch$sendSuccess(() -> Text.literal("LTED：已打开仪表板"), false);
            } else {
                source.arch$sendSuccess(() -> Text.literal("LTED：打开失败 —— " + failure
                        + "（详细堆栈见 logs/latest.log 的 [lte] 行）"), false);
            }
        });
        return 1;
    }

    private static int depNext(final ClientCommandRegistrationEvent.ClientCommandSourceStack source) {
        final DepOnWallOrient.Mode mode = DepOnWallOrient.cycle();
        source.arch$sendSuccess(() -> Text.literal("LTED：倒数器方向 → " + mode.id() + "（" + mode.label()
                + "）— 屏幕面积不变，只有数字的朝向变；再执行一次 /mtr_lte dep 继续翻"), false);
        return 1;
    }

    private static int depStatus(final ClientCommandRegistrationEvent.ClientCommandSourceStack source) {
        source.arch$sendSuccess(() -> Text.literal(DepOnWallOrient.statusLine()
                + "；取证：" + (DepOnWallDebug.enabled() ? "on" : "off")
                + "（/mtr_lte dep debug on|off）"), false);
        return 1;
    }

    private static int depSet(final ClientCommandRegistrationEvent.ClientCommandSourceStack source, final String raw) {
        final DepOnWallOrient.Mode mode = DepOnWallOrient.Mode.byId(raw);
        if (mode == null) {
            source.arch$sendSuccess(() -> Text.literal("LTED：不认识的方向 \"" + raw
                    + "\"，可用：normal / mirror / flip / rotate"), false);
            return 0;
        }
        DepOnWallOrient.set(mode);
        source.arch$sendSuccess(() -> Text.literal("LTED：倒数器方向 = " + mode.id() + "（" + mode.label() + "）"), false);
        return 1;
    }

    private static int depDebugStatus(final ClientCommandRegistrationEvent.ClientCommandSourceStack source) {
        source.arch$sendSuccess(() -> Text.literal(DepOnWallDebug.statusLine()), false);
        return 1;
    }

    private static int setDepDebug(final ClientCommandRegistrationEvent.ClientCommandSourceStack source, final boolean on) {
        DepOnWallDebug.set(on);
        source.arch$sendSuccess(() -> Text.literal("LTED：倒数器取证 = " + (on ? "on" : "off")
                + (on
                        ? "（每块牌子每秒一行 [lte] dep: …，看 firstArrival / sec / dwell / phase）"
                        : "（已停止打点）")), false);
        return 1;
    }
}
