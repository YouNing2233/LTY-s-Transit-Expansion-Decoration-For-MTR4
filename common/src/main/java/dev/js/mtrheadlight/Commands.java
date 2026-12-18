package dev.js.mtrheadlight;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.js.mtrheadlight.decor.LtedDashboardScreen;
import dev.js.mtrheadlight.xiamen.dep.DepOnWallDebug;
import dev.js.mtrheadlight.xiamen.dep.DepOnWallOrient;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.text.Text;

public final class Commands {

    private static final String NAME = "mtr_lte";

    private static final String LEGACY_NAME = "externallights";

    private Commands() {
    }

    public static void register() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            dispatcher.register(root(ClientCommandManager.literal(NAME)));
            dispatcher.register(root(ClientCommandManager.literal(LEGACY_NAME)));
            LteLog.LOGGER.info("[lte] commands registered: /{} dep={{}}", NAME);
        });
    }

    private static LiteralArgumentBuilder<FabricClientCommandSource> root(
            final LiteralArgumentBuilder<FabricClientCommandSource> root) {
        return root
                .executes(context -> openDashboard(context.getSource()))

                .then(ClientCommandManager.literal("dep")
                        .executes(context -> depNext(context.getSource()))
                        .then(ClientCommandManager.literal("status")
                                .executes(context -> depStatus(context.getSource())))
                        .then(ClientCommandManager.literal("next")
                                .executes(context -> depNext(context.getSource())))
                        .then(ClientCommandManager.literal("normal")
                                .executes(context -> depSet(context.getSource(), "normal")))
                        .then(ClientCommandManager.literal("mirror")
                                .executes(context -> depSet(context.getSource(), "mirror")))
                        .then(ClientCommandManager.literal("flip")
                                .executes(context -> depSet(context.getSource(), "flip")))
                        .then(ClientCommandManager.literal("rotate")
                                .executes(context -> depSet(context.getSource(), "rotate")))

                        .then(ClientCommandManager.literal("debug")
                                .executes(context -> depDebugStatus(context.getSource()))
                                .then(ClientCommandManager.literal("status")
                                        .executes(context -> depDebugStatus(context.getSource())))
                                .then(ClientCommandManager.literal("on")
                                        .executes(context -> setDepDebug(context.getSource(), true)))
                                .then(ClientCommandManager.literal("off")
                                        .executes(context -> setDepDebug(context.getSource(), false)))
                                .then(ClientCommandManager.argument("state",
                                                StringArgumentType.word())
                                        .suggests((context, builder) -> builder
                                                .suggest("on")
                                                .suggest("off")
                                                .buildFuture())
                                        .executes(context -> setDepDebug(context.getSource(),
                                                "on".equalsIgnoreCase(
                                                        StringArgumentType.getString(context,
                                                                "state"))))))
                        .then(ClientCommandManager.argument("mode", StringArgumentType.word())
                                .suggests((context, builder) -> builder
                                        .suggest("normal")
                                        .suggest("mirror")
                                        .suggest("flip")
                                        .suggest("rotate")
                                        .buildFuture())
                                .executes(context -> depSet(context.getSource(),
                                        StringArgumentType.getString(context, "mode")))));
    }

    private static int openDashboard(final FabricClientCommandSource source) {

        LtedDashboardScreen.openAsync(failure -> {
            if (failure == null) {
                source.sendFeedback(Text.literal("LTED：已打开仪表板"));
            } else {
                source.sendFeedback(Text.literal("LTED：打开失败 —— " + failure
                        + "（详细堆栈见 logs/latest.log 的 [lte] 行）"));
            }
        });
        return 1;
    }

    private static int depNext(final FabricClientCommandSource source) {
        final DepOnWallOrient.Mode mode = DepOnWallOrient.cycle();
        source.sendFeedback(Text.literal("LTED：倒数器方向 → " + mode.id() + "（" + mode.label()
                + "）— 屏幕面积不变，只有数字的朝向变；再执行一次 /mtr_lte dep 继续翻"));
        return 1;
    }

    private static int depStatus(final FabricClientCommandSource source) {
        source.sendFeedback(Text.literal(DepOnWallOrient.statusLine()
                + "；取证：" + (DepOnWallDebug.enabled() ? "on" : "off")
                + "（/mtr_lte dep debug on|off）"));
        return 1;
    }

    private static int depSet(final FabricClientCommandSource source, final String raw) {
        final DepOnWallOrient.Mode mode = DepOnWallOrient.Mode.byId(raw);
        if (mode == null) {
            source.sendFeedback(Text.literal("LTED：不认识的方向 \"" + raw
                    + "\"，可用：normal / mirror / flip / rotate"));
            return 0;
        }
        DepOnWallOrient.set(mode);
        source.sendFeedback(Text.literal("LTED：倒数器方向 = " + mode.id() + "（" + mode.label() + "）"));
        return 1;
    }

    private static int depDebugStatus(final FabricClientCommandSource source) {
        source.sendFeedback(Text.literal(DepOnWallDebug.statusLine()));
        return 1;
    }

    private static int setDepDebug(final FabricClientCommandSource source, final boolean on) {
        DepOnWallDebug.set(on);
        source.sendFeedback(Text.literal("LTED：倒数器取证 = " + (on ? "on" : "off")
                + (on
                        ? "（每块牌子每秒一行 [lte] dep: …，看 firstArrival / sec / dwell / phase）"
                        : "（已停止打点）")));
        return 1;
    }
}
