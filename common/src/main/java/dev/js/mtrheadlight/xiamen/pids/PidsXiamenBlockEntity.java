
package dev.js.mtrheadlight.xiamen.pids;

import java.util.Arrays;

import mtr.data.IPIDS;
import net.minecraft.block.BlockState;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.BlockPos;

public class PidsXiamenBlockEntity extends IPIDS.TileEntityPIDS {

    private static final String ADVERTISEMENT_INDEX_TAG = "xiamen_advertisement_index";
    private static final String AD_CATEGORIES_TAG = "xiamen_ad_categories";
    private static final String AD_IMAGE_TAG = "xiamen_ad_image";

    private int advertisementIndex;

    private long[] adCategories;

    private String adImage;

    private final PidsXiamenBlock.Kind kind;

    public PidsXiamenBlockEntity(final BlockPos pos, final BlockState state) {
        super(PidsXiamenObjects.entityType(), pos, state);

        this.kind = state != null && state.getBlock() instanceof PidsXiamenBlock block
                ? block.kind() : PidsXiamenBlock.Kind.METRO;
    }

    protected PidsXiamenBlockEntity(final net.minecraft.block.entity.BlockEntityType<?> type,
                                    final BlockPos pos, final BlockState state,
                                    final PidsXiamenBlock.Kind kind) {
        super(type, pos, state);
        this.kind = kind == null ? PidsXiamenBlock.Kind.METRO : kind;
    }

    @Override
    public int getMaxArrivals() {
        return PidsXiamenLayout.rowsOf(this.kind == PidsXiamenBlock.Kind.BRT);
    }

    @Override
    public int getLinesPerArrival() {
        return PidsXiamenLayout.LINES_PER_ARRIVAL;
    }

    public int getAdvertisementIndex() {
        return this.advertisementIndex;
    }

    public void setAdvertisementIndex(final int index) {
        this.advertisementIndex = Math.max(0, index);
        this.markDirty();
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
        this.markDirty();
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
        this.markDirty();
    }

    @Override
    public void readCompoundTag(final NbtCompound nbt) {
        super.readCompoundTag(nbt);
        this.advertisementIndex = nbt.contains(ADVERTISEMENT_INDEX_TAG)
                ? nbt.getInt(ADVERTISEMENT_INDEX_TAG) : 0;
        this.adCategories = nbt.contains(AD_CATEGORIES_TAG)
                ? nbt.getLongArray(AD_CATEGORIES_TAG) : null;
        this.adImage = nbt.contains(AD_IMAGE_TAG) ? nbt.getString(AD_IMAGE_TAG) : null;
    }

    @Override
    public void writeCompoundTag(final NbtCompound nbt) {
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
