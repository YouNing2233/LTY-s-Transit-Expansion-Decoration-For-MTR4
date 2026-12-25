
package dev.js.mtrheadlight.xiamen.esb;

import net.minecraft.util.math.BlockPos;
import org.jetbrains.annotations.Nullable;

public final class XiamenEsbStations {

    public static final int CLOSE_RADIUS = 8;

    public static final int CLOSE_VERTICAL = 6;

    public static final int CLOSE_HORIZONTAL = 6;

    private XiamenEsbStations() {
    }

    public record Resolved(long platformId, String stationName, String platformName) {

        public String name() {
            if (this.stationName != null && !this.stationName.isBlank()) {
                return this.stationName;
            }
            return this.platformName == null || this.platformName.isBlank() ? "未命名车站" : this.platformName;
        }

        public String platformName() {
            return this.platformName == null ? "" : this.platformName;
        }
    }

    @Nullable
    public static Resolved resolveClient(final BlockPos pos) {
        if (pos == null) {
            return null;
        }
        try {
            final long platformId = dev.js.mtrheadlight.bind.Mtr4Client.closePlatformId(
                    pos, CLOSE_HORIZONTAL, CLOSE_VERTICAL);
            if (platformId == 0L) {
                return null;
            }
            final org.mtr.core.data.Platform platform = dev.js.mtrheadlight.bind.Mtr4Client.platformById(platformId);
            final org.mtr.core.data.Station station = dev.js.mtrheadlight.bind.Mtr4Client.stationOfPlatform(platformId);
            final String platformName = platform == null || platform.getStationName() == null
                    ? "" : platform.getStationName();
            final String stationName = station != null && station.getName() != null
                    ? station.getName() : platformName;
            return new Resolved(platformId, stationName, platformName);
        } catch (final Throwable t) {
            return null;
        }
    }
}
