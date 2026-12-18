package dev.js.mtrheadlight.security;

import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionUtil;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

public class LiquidScannerBlockEntity extends BlockEntity {

    private static final String TAG_CONFIGURED = "configured";

    private static final String TAG_CONFISCATE = "confiscate";

    private static final String TAG_LIST_VERSION = "ListVersion";

    private static final int LIST_VERSION = 1;

    private boolean configured;

    private final Set<Identifier> confiscate = new LinkedHashSet<>();

    public LiquidScannerBlockEntity(final BlockPos pos, final BlockState state) {
        super(SecurityObjects.liquidScannerEntityType(), pos, state);
    }

    public boolean isConfigured() {
        return this.configured;
    }

    public Set<Identifier> confiscate() {
        return java.util.Collections.unmodifiableSet(this.confiscate);
    }

    public boolean shouldConfiscate(final ItemStack stack) {
        if (!this.configured) {
            return LiquidScannerBlock.isHarmful(stack) || LiquidScannerBlock.isConfiscatedByDefault(stack);
        }
        final Identifier id = LiquidScannerBlock.liquidId(stack);
        return id != null && this.confiscate.contains(id);
    }

    public static Identifier potionId(final ItemStack stack) {
        return LiquidScannerBlock.liquidId(stack);
    }

    public void setConfiscate(final Collection<Identifier> ids) {
        this.confiscate.clear();
        if (ids != null) {
            this.confiscate.addAll(ids);
        }
        this.configured = true;
        this.markDirty();
    }

    @Override
    public void writeNbt(final NbtCompound nbt) {
        super.writeNbt(nbt);
        nbt.putBoolean(TAG_CONFIGURED, this.configured);
        nbt.putInt(TAG_LIST_VERSION, LIST_VERSION);
        final NbtList list = new NbtList();
        for (final Identifier id : this.confiscate) {
            list.add(NbtString.of(id.toString()));
        }
        nbt.put(TAG_CONFISCATE, list);
    }

    @Override
    public void readNbt(final NbtCompound nbt) {
        super.readNbt(nbt);
        this.configured = nbt.getBoolean(TAG_CONFIGURED);
        this.confiscate.clear();
        final NbtList list = nbt.getList(TAG_CONFISCATE, NbtElement.STRING_TYPE);
        for (int i = 0; i < list.size(); i++) {
            final Identifier id = Identifier.tryParse(list.getString(i));
            if (id != null) {
                this.confiscate.add(id);
            }
        }

        if (this.configured && nbt.getInt(TAG_LIST_VERSION) < 1) {
            this.confiscate.add(LiquidScannerBlock.LIQUID_LAVA);
        }
    }
}
