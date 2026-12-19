package dev.js.mtrheadlight.decor;

import net.minecraft.block.AbstractBlock;
import org.mtr.mapping.holder.BlockSettings;
import org.mtr.mod.block.BlockPlatform;

public class MarblePlatformBlock extends BlockPlatform {

    public MarblePlatformBlock(final AbstractBlock.Settings settings) {
        super(new BlockSettings(settings), false);
    }
}
