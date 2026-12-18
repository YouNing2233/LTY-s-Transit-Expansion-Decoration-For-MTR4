
package dev.js.mtrheadlight.xiamen.pids;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.network.PacketByteBuf;

public final class PidsAdSet {

    public static final int MAX_IMAGES = 64;

    private static final String ENABLED_TAG = "enabled";
    private static final String IMAGES_TAG = "images";

    private boolean enabled;
    private final List<String> images = new ArrayList<>();

    public PidsAdSet() {
    }

    public PidsAdSet(final boolean enabled, final List<String> images) {
        this.enabled = enabled;
        if (images != null) {
            for (final String image : images) {
                this.add(image);
            }
        }
    }

    public boolean enabled() {
        return this.enabled;
    }

    public List<String> images() {
        return Collections.unmodifiableList(this.images);
    }

    public int size() {
        return this.images.size();
    }

    public boolean contains(final String image) {
        return image != null && this.images.contains(image);
    }

    public void setEnabled(final boolean on) {
        this.enabled = on;
    }

    public void add(final String image) {
        if (image == null || image.isBlank() || this.images.size() >= MAX_IMAGES) {
            return;
        }
        if (!this.images.contains(image)) {
            this.images.add(image);
        }
    }

    public boolean remove(final String image) {
        return image != null && this.images.remove(image);
    }

    public void clear() {
        this.images.clear();
    }

    public PidsAdSet copy() {
        return new PidsAdSet(this.enabled, this.images);
    }

    public void copyFrom(final PidsAdSet other) {
        this.enabled = other != null && other.enabled;
        this.images.clear();
        if (other != null) {
            for (final String image : other.images) {
                this.add(image);
            }
        }
    }

    public List<PidsXiamenAds.Ad> resolve() {
        if (!this.enabled || this.images.isEmpty()) {
            return null;
        }
        final List<PidsXiamenAds.Ad> out = new ArrayList<>(this.images.size());
        for (final String image : this.images) {
            final PidsXiamenAds.Ad ad = PidsXiamenAds.adWithImage(image);
            if (ad != null && ad.image() != null) {
                out.add(ad);
            }
        }
        return out.isEmpty() ? null : Collections.unmodifiableList(out);
    }

    public NbtCompound writeNbt(final NbtCompound nbt) {
        nbt.putBoolean(ENABLED_TAG, this.enabled);
        final NbtList list = new NbtList();
        for (final String image : this.images) {
            list.add(NbtString.of(image));
        }
        nbt.put(IMAGES_TAG, list);
        return nbt;
    }

    public static PidsAdSet readNbt(final NbtCompound nbt) {
        final PidsAdSet out = new PidsAdSet();
        if (nbt == null) {
            return out;
        }
        out.enabled = nbt.getBoolean(ENABLED_TAG);
        final NbtList list = nbt.getList(IMAGES_TAG, NbtElement.STRING_TYPE);
        for (int i = 0; i < list.size(); i++) {
            out.add(list.getString(i));
        }
        return out;
    }

    public void writeBuf(final PacketByteBuf buf) {
        buf.writeBoolean(this.enabled);
        buf.writeVarInt(this.images.size());
        for (final String image : this.images) {
            buf.writeString(image);
        }
    }

    public static PidsAdSet readBuf(final PacketByteBuf buf) {
        final PidsAdSet out = new PidsAdSet();
        out.enabled = buf.readBoolean();
        final int count = Math.max(0, Math.min(buf.readVarInt(), MAX_IMAGES));
        for (int i = 0; i < count; i++) {
            out.add(buf.readString(256));
        }
        return out;
    }
}
