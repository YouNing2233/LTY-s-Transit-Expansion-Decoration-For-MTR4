package dev.js.mtrheadlight.decor;

import net.minecraft.block.AbstractBlock;
import org.mtr.mapping.holder.BlockSettings;
import org.mtr.mod.block.BlockPlatform;

public class RccPlatformBlock extends BlockPlatform {

    public RccPlatformBlock(final AbstractBlock.Settings settings, final boolean indented) {
        super(new BlockSettings(settings), indented);
    }
}
