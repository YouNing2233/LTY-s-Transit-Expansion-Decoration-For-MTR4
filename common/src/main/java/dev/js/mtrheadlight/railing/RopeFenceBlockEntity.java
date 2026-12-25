package dev.js.mtrheadlight.railing;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public class RopeFenceBlockEntity extends BlockEntity {

    private static final String TAG_LINKS = "Links";

    private static final String TAG_POS = "Pos";

    private static final String TAG_CONFIG = "Config";

    public static final class Link {
        private final BlockPos pos;
        private final RopeConfig config;

        public Link(final BlockPos pos, final RopeConfig config) {
            this.pos = pos.toImmutable();
            this.config = config == null ? new RopeConfig() : config.copy();
        }

        public BlockPos pos() {
            return this.pos;
        }

        public RopeConfig config() {
            return this.config.copy();
        }
    }

    private final List<Link> links = new ArrayList<>();

    public RopeFenceBlockEntity(final BlockPos pos, final BlockState state) {

        super(RopeFenceBlocks.entityType(), pos, state == null ? Blocks.AIR.getDefaultState() : state);
    }

    public List<BlockPos> links() {
        final List<BlockPos> out = new ArrayList<>(this.links.size());
        for (final Link link : this.links) {
            out.add(link.pos());
        }
        return out;
    }

    public List<Link> linkEntries() {
        final List<Link> out = new ArrayList<>(this.links.size());
        for (final Link link : this.links) {
            out.add(new Link(link.pos(), link.config));
        }
        return out;
    }

    public boolean hasLink(final BlockPos peer) {
        if (peer == null) {
            return false;
        }
        for (final Link link : this.links) {
            if (link.pos().equals(peer)) {
                return true;
            }
        }
        return false;
    }

    public RopeConfig configFor(final BlockPos peer) {
        if (peer != null) {
            for (final Link link : this.links) {
                if (link.pos().equals(peer)) {
                    return link.config();
                }
            }
        }
        return new RopeConfig();
    }

    public boolean addLink(final BlockPos peer) {
        return addLink(peer, new RopeConfig());
    }

    public boolean addLink(final BlockPos peer, final RopeConfig config) {
        if (peer == null || peer.equals(this.pos) || hasLink(peer)) {
            return false;
        }
        this.links.add(new Link(peer, config));
        return true;
    }

    public boolean removeLink(final BlockPos peer) {
        if (peer == null) {
            return false;
        }
        for (int i = 0; i < this.links.size(); i++) {
            if (this.links.get(i).pos().equals(peer)) {
                this.links.remove(i);
                return true;
            }
        }
        return false;
    }

    public void unlinkAll(final World world) {
        if (world == null || world.isClient || this.links.isEmpty()) {
            this.links.clear();
            return;
        }
        for (final BlockPos peer : links()) {
            if (!world.isChunkLoaded(peer.getX() >> 4, peer.getZ() >> 4)) {
                continue;
            }
            if (world.getBlockEntity(peer) instanceof RopeFenceBlockEntity other && other.removeLink(this.pos)) {
                other.markLinksChanged();
            }
        }
        this.links.clear();
    }

    public void markLinksChanged() {
        this.markDirty();
        final World world = this.world;
        if (world == null) {
            return;
        }
        RopeSegmentManager.onLinksChanged(world, this.pos);
        if (world.isClient) {
            return;
        }
        final BlockState state = world.getBlockState(this.pos);
        world.updateListeners(this.pos, state, state, Block.NOTIFY_LISTENERS);
    }

    @Override
    public void setWorld(final World world) {
        super.setWorld(world);
        if (world != null) {
            RopeSegmentManager.onLinksChanged(world, this.pos);
        }
    }

    @Override
    public void markRemoved() {
        super.markRemoved();
        final World world = this.world;
        if (world != null) {
            RopeSegmentManager.onNodeRemoved(world, this.pos);
        }
    }

    @Override
    public void writeNbt(final NbtCompound nbt) {
        super.writeNbt(nbt);
        final NbtList list = new NbtList();
        for (final Link link : this.links) {
            final NbtCompound child = new NbtCompound();
            child.putLong(TAG_POS, link.pos().asLong());
            final NbtCompound cfg = new NbtCompound();
            link.config.writeNbt(cfg);
            child.put(TAG_CONFIG, cfg);
            list.add(child);
        }
        nbt.put(TAG_LINKS, list);
    }

    @Override
    public void readNbt(final NbtCompound nbt) {
        super.readNbt(nbt);
        this.links.clear();
        if (nbt.contains(TAG_LINKS, NbtElement.LONG_ARRAY_TYPE)) {

            for (final long packed : nbt.getLongArray(TAG_LINKS)) {
                this.links.add(new Link(BlockPos.fromLong(packed), new RopeConfig()));
            }
        } else {
            final NbtList list = nbt.getList(TAG_LINKS, NbtElement.COMPOUND_TYPE);
            for (int i = 0; i < list.size(); i++) {
                final NbtCompound child = list.getCompound(i);
                final BlockPos peer = BlockPos.fromLong(child.getLong(TAG_POS));
                final RopeConfig cfg = child.contains(TAG_CONFIG, NbtElement.COMPOUND_TYPE)
                        ? RopeConfig.readNbt(child.getCompound(TAG_CONFIG))
                        : new RopeConfig();
                this.links.add(new Link(peer, cfg));
            }
        }

        if (this.world != null) {
            RopeSegmentManager.onLinksChanged(this.world, this.pos);
        }
    }

    @Override
    public NbtCompound toInitialChunkDataNbt() {
        return this.createNbt();
    }

    @Override
    public Packet<ClientPlayPacketListener> toUpdatePacket() {
        return BlockEntityUpdateS2CPacket.create(this);
    }
}
