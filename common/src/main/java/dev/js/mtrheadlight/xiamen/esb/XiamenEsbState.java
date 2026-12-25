package dev.js.mtrheadlight.xiamen.esb;

import dev.js.mtrheadlight.LteLog;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.datafixer.DataFixTypes;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.PersistentState;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

public final class XiamenEsbState extends PersistentState {

    public static final String ID = "mtrlte_esb";

    private static final String TAG_ENTRIES = "Engagements";
    private static final String TAG_DIMENSION = "Dimension";
    private static final String TAG_PLATFORM = "PlatformId";
    private static final String TAG_PLATFORM_NAME = "PlatformName";

    private static final String TAG_LEGACY_STATION = "StationId";
    private static final String TAG_STATION_NAME = "StationName";
    private static final String TAG_BUTTONS = "Buttons";
    private static final String TAG_TRAINS = "Trains";
    private static final String TAG_BY = "By";
    private static final String TAG_BY_NAME = "ByName";
    private static final String TAG_DISPATCH_UNSUPPORTED = "DispatchUnsupported";

    private final Map<Key, Engagement> entries = new LinkedHashMap<>();

    public XiamenEsbState() {
    }

    public XiamenEsbState(final NbtCompound nbt) {
        this.read(nbt);
    }

    public static XiamenEsbState get(final MinecraftServer server) {
        if (server == null) {
            return new XiamenEsbState();
        }
        final ServerWorld overworld = server.getOverworld();
        if (overworld == null) {
            return new XiamenEsbState();
        }
        return overworld.getPersistentStateManager()
                .getOrCreate(new PersistentState.Type<>(XiamenEsbState::new, XiamenEsbState::new, DataFixTypes.LEVEL), ID);
    }

    public record Key(RegistryKey<World> dimension, long platformId) {
    }

    public static final class Engagement {

        public final RegistryKey<World> dimension;
        public final long platformId;

        public String stationName = "";

        public String platformName = "";

        public final Set<BlockPos> buttons = new LinkedHashSet<>();

        public final Set<Long> trains = new LinkedHashSet<>();

        public UUID by;
        public String byName = "";

        public boolean dispatchUnsupported;

        public Engagement(final RegistryKey<World> dimension, final long platformId) {
            this.dimension = dimension;
            this.platformId = platformId;
        }

        public Key key() {
            return new Key(this.dimension, this.platformId);
        }
    }

    @Nullable
    public Engagement find(final RegistryKey<World> dimension, final long platformId) {
        return this.entries.get(new Key(dimension, platformId));
    }

    @Nullable
    public Engagement findByButton(final RegistryKey<World> dimension, final BlockPos pos) {
        for (final Engagement engagement : this.entries.values()) {
            if (engagement.dimension.equals(dimension) && engagement.buttons.contains(pos)) {
                return engagement;
            }
        }
        return null;
    }

    public Collection<Engagement> all() {
        return new ArrayList<>(this.entries.values());
    }

    public boolean isEmpty() {
        return this.entries.isEmpty();
    }

    public Engagement put(final Engagement engagement) {
        this.entries.put(engagement.key(), engagement);
        this.markDirty();
        return engagement;
    }

    public void remove(final Engagement engagement) {
        if (this.entries.remove(engagement.key()) != null) {
            this.markDirty();
        }
    }

    public void touch() {
        this.markDirty();
    }

    @Override
    public NbtCompound writeNbt(final NbtCompound nbt) {
        final NbtList list = new NbtList();
        for (final Engagement engagement : this.entries.values()) {
            final NbtCompound tag = new NbtCompound();
            tag.putString(TAG_DIMENSION, engagement.dimension.getValue().toString());
            tag.putLong(TAG_PLATFORM, engagement.platformId);
            tag.putString(TAG_PLATFORM_NAME, engagement.platformName == null ? "" : engagement.platformName);
            tag.putString(TAG_STATION_NAME, engagement.stationName == null ? "" : engagement.stationName);
            final long[] buttons = new long[engagement.buttons.size()];
            int i = 0;
            for (final BlockPos pos : engagement.buttons) {
                buttons[i++] = pos.asLong();
            }
            tag.putLongArray(TAG_BUTTONS, buttons);
            final long[] trains = new long[engagement.trains.size()];
            i = 0;
            for (final Long id : engagement.trains) {
                if (id != null) {
                    trains[i++] = id.longValue();
                }
            }
            tag.putLongArray(TAG_TRAINS, trains);
            tag.putString(TAG_BY, engagement.by == null ? "" : engagement.by.toString());
            tag.putString(TAG_BY_NAME, engagement.byName == null ? "" : engagement.byName);
            tag.putBoolean(TAG_DISPATCH_UNSUPPORTED, engagement.dispatchUnsupported);
            list.add(tag);
        }
        nbt.put(TAG_ENTRIES, list);
        return nbt;
    }

    private void read(final NbtCompound nbt) {
        if (!nbt.contains(TAG_ENTRIES, NbtElement.LIST_TYPE)) {
            return;
        }
        final NbtList list = nbt.getList(TAG_ENTRIES, NbtElement.COMPOUND_TYPE);
        for (int i = 0; i < list.size(); i++) {
            final NbtCompound tag = list.getCompound(i);
            try {
                final RegistryKey<World> dimension = dimensionOf(tag.getString(TAG_DIMENSION));
                if (dimension == null) {
                    continue;
                }
                final long platformId = tag.getLong(TAG_PLATFORM);
                if (platformId <= 0L) {

                    if (tag.contains(TAG_LEGACY_STATION)) {
                        LteLog.LOGGER.info("[lte] esb: ignoring legacy station-based engagement (stationId={})",
                                Long.valueOf(tag.getLong(TAG_LEGACY_STATION)));
                    }
                    continue;
                }
                final Engagement engagement = new Engagement(dimension, platformId);
                engagement.stationName = tag.getString(TAG_STATION_NAME);
                engagement.platformName = tag.getString(TAG_PLATFORM_NAME);
                for (final long packed : tag.getLongArray(TAG_BUTTONS)) {
                    engagement.buttons.add(BlockPos.fromLong(packed));
                }
                for (final long trainId : tag.getLongArray(TAG_TRAINS)) {
                    if (trainId != 0L) {
                        engagement.trains.add(Long.valueOf(trainId));
                    }
                }
                final String by = tag.getString(TAG_BY);
                if (!by.isBlank()) {
                    try {
                        engagement.by = UUID.fromString(by);
                    } catch (final IllegalArgumentException ignored) {
                        engagement.by = null;
                    }
                }
                engagement.byName = tag.getString(TAG_BY_NAME);
                engagement.dispatchUnsupported = tag.getBoolean(TAG_DISPATCH_UNSUPPORTED);
                this.entries.put(engagement.key(), engagement);
            } catch (final Throwable t) {
                LteLog.LOGGER.warn("[lte] esb: skipping unreadable engagement entry #{}", Integer.valueOf(i), t);
            }
        }
    }

    @Nullable
    private static RegistryKey<World> dimensionOf(final String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        final Identifier id = Identifier.tryParse(value);
        return id == null ? null : RegistryKey.of(RegistryKeys.WORLD, id);
    }

    public List<Long> platformIds() {
        final List<Long> ids = new ArrayList<>();
        for (final Engagement engagement : this.entries.values()) {
            ids.add(Long.valueOf(engagement.platformId));
        }
        return ids;
    }
}
