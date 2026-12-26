package dev.js.mtrheadlight.mixin.vanilla;

import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.network.ServerPlayerInteractionManager;
import net.minecraft.server.world.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ServerPlayerInteractionManager.class)
public interface RopeFenceServerInteractionAccessor {

    @Accessor("world")
    ServerWorld mtrlte$world();

    @Accessor("player")
    ServerPlayerEntity mtrlte$player();
}
