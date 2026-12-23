
package dev.js.mtrheadlight.xiamen.pids;

import java.util.Arrays;

import net.minecraft.block.Blocks;
import org.mtr.mapping.holder.BlockEntityType;
import org.mtr.mapping.holder.BlockPos;
import org.mtr.mapping.holder.BlockState;
import org.mtr.mapping.holder.CompoundTag;
import org.mtr.mod.block.BlockPIDSBase;

public class PidsXiamenBlockEntity extends BlockPIDSBase.BlockEntityBase {

    private static final String ADVERTISEMENT_INDEX_TAG = "xiamen_advertisement_index";
    private static final String AD_CATEGORIES_TAG = "xiamen_ad_categories";
    private static final String AD_IMAGE_TAG = "xiamen_ad_image";

    private int advertisementIndex;

    private long[] adCategories;

    private String adImage;

    private final PidsXiamenBlock.Kind kind;

    public PidsXiamenBlockEntity(final net.minecraft.util.math.BlockPos pos, final net.minecraft.block.BlockState state) {
        this(new BlockPos(pos), new BlockState(state == null ? Blocks.AIR.getDefaultState() : state), kindOf(state));
    }

    public PidsXiamenBlockEntity(final BlockPos pos, final BlockState state, final PidsXiamenBlock.Kind kind) {
        this(new BlockEntityType<>(PidsXiamenObjects.entityType()), pos, state, kind,
                PidsXiamenLayout.rowsOf(kind == PidsXiamenBlock.Kind.BRT));
    }

    protected PidsXiamenBlockEntity(final BlockEntityType<?> type, final BlockPos pos, final BlockState state,
                                    final PidsXiamenBlock.Kind kind, final int maxArrivals) {
        super(maxArrivals, PidsXiamenBlock.MAPPED_CAN_STORE, PidsXiamenBlock.MAPPED_DATA_POS, type, pos, state);
        this.kind = kind == null ? PidsXiamenBlock.Kind.METRO : kind;
    }

    private static PidsXiamenBlock.Kind kindOf(final net.minecraft.block.BlockState state) {
        return state != null && state.getBlock() instanceof PidsXiamenBlock block
                ? block.kind() : PidsXiamenBlock.Kind.METRO;
    }

    public PidsXiamenBlock.Kind kind() {
        return this.kind;
    }

    public int getMaxArrivals() {
        return this.maxArrivals;
    }

    public int getLinesPerArrival() {
        return PidsXiamenLayout.LINES_PER_ARRIVAL;
    }

    public long getPlatformId() {
        try {
            final org.mtr.libraries.it.unimi.dsi.fastutil.longs.LongAVLTreeSet ids = this.getPlatformIds();
            if (ids != null && !ids.isEmpty()) {
                return ids.firstLong();
            }
            final org.mtr.mapping.holder.World world = this.getWorld2();
            if (world == null) {
                return 0L;
            }
            return dev.js.mtrheadlight.bind.Mtr4Client.closePlatformId(this.getPos2().data);
        } catch (final Throwable ignored) {
            return 0L;
        }
    }

    @Override
    public boolean showArrivalNumber() {
        return true;
    }

    @Override
    public boolean alternateLines() {
        return false;
    }

    @Override
    public int textColorArrived() {
        return 0xFF9900;
    }

    @Override
    public int textColor() {
        return 0xFF9900;
    }

    public void syncData() {
        try {
            this.markDirty2();
            final org.mtr.mapping.holder.World world = this.getWorld2();
            if (world != null && world.data != null) {
                final net.minecraft.world.World vanilla = world.data;
                final net.minecraft.block.BlockState state = this.getCachedState2().data;
                vanilla.updateListeners(this.getPos2().data, state, state, net.minecraft.block.Block.NOTIFY_ALL);
            }
        } catch (Throwable ignored) {

        }
    }

    public int getAdvertisementIndex() {
        return this.advertisementIndex;
    }

    public void setAdvertisementIndex(final int index) {
        this.advertisementIndex = Math.max(0, index);
        this.markDirty2();
    }

    public long[] getAdCategories() {
        final long[] value = this.adCategories;
        return value == null ? new long[0] : value.clone();
    }

    public boolean hasOwnAdSelection() {
        final long[] value = this.adCategories;
        return (value != null && value.length > 0) || hasAdImage();
    }

    public String getAdImage() {
        final String value = this.adImage;
        return value == null ? "" : value;
    }

    public void setAdImage(final String image) {
        final String clean = normalizeImage(image);
        this.adImage = clean;
        if (clean != null) {
            this.adCategories = null;
        }
        this.markDirty2();
    }

    private boolean hasAdImage() {
        final String value = this.adImage;
        return value != null && !value.isEmpty();
    }

    private static String normalizeImage(final String image) {
        if (image == null) {
            return null;
        }
        final String trimmed = image.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        return trimmed.length() > 256 ? trimmed.substring(0, 256) : trimmed;
    }

    public java.util.List<PidsXiamenAds.Ad> getAds() {
        if (hasAdImage()) {
            final PidsXiamenAds.Ad ad = PidsXiamenAds.adWithImage(this.adImage);
            if (ad != null) {
                return java.util.Collections.singletonList(ad);
            }
        }
        return PidsXiamenAds.adsFor(this.adCategories);
    }

    public void setAdCategories(final long[] ids) {
        if (ids == null || ids.length == 0) {
            this.adCategories = null;
        } else {
            final long[] clean = Arrays.stream(ids).distinct().toArray();
            this.adCategories = clean.length == 0 ? null : clean;
        }
        if (this.adCategories != null) {
            this.adImage = null;
        }
        this.markDirty2();
    }

    @Override
    public void readCompoundTag(final CompoundTag nbt) {
        super.readCompoundTag(nbt);
        this.advertisementIndex = nbt.contains(ADVERTISEMENT_INDEX_TAG)
                ? nbt.getInt(ADVERTISEMENT_INDEX_TAG) : 0;
        this.adCategories = nbt.contains(AD_CATEGORIES_TAG)
                ? nbt.getLongArray(AD_CATEGORIES_TAG) : null;
        this.adImage = nbt.contains(AD_IMAGE_TAG) ? nbt.getString(AD_IMAGE_TAG) : null;
    }

    @Override
    public void writeCompoundTag(final CompoundTag nbt) {
        super.writeCompoundTag(nbt);
        nbt.putInt(ADVERTISEMENT_INDEX_TAG, this.advertisementIndex);
        if (this.adCategories != null && this.adCategories.length > 0) {
            nbt.putLongArray(AD_CATEGORIES_TAG, this.adCategories);
        }
        if (hasAdImage()) {
            nbt.putString(AD_IMAGE_TAG, this.adImage);
        }
    }
}
