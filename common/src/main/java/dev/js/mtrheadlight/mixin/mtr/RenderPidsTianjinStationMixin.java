package dev.js.mtrheadlight.mixin.mtr;

import dev.js.mtrheadlight.bind.PidsStationResolver;
import mtr.data.DataCache;
import mtr.data.RailwayData;
import mtr.data.Station;
import net.minecraft.util.math.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.Set;

@Mixin(targets = "ziyue.tjmetro.render.RenderPIDSTianjin", remap = false)
public abstract class RenderPidsTianjinStationMixin {

    @Redirect(
            method = "getSchedules",
            at = @At(value = "INVOKE", target = "Lmtr/data/RailwayData;getStation"),
            remap = false)
    private Station lte$stationOfThisScreen(final Set<Station> stations,
                                                   final DataCache dataCache,
                                                   final BlockPos pos) {
        try {
            final PidsStationResolver.Result result =
                    PidsStationResolver.resolve(stations, dataCache, pos);
            PidsStationResolver.log("tj", pos, result);
            return result.station();
        } catch (Throwable t) {
            try {
                return RailwayData.getStation(stations, dataCache, pos);
            } catch (Throwable ignored) {
                return null;
            }
        }
    }
}
