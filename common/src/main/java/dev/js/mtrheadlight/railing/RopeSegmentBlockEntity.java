package dev.js.mtrheadlight.railing;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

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
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.World;

public class RopeSegmentBlockEntity extends BlockEntity {

    private static final String TAG_ROPES = "Ropes";
    private static final String TAG_A = "A";
    private static final String TAG_B = "B";
    private static final String TAG_BOXES = "Boxes";
    private static final String TAG_CONFIG = "Config";

    public record PairKey(long a, long b) {
        public static PairKey of(final BlockPos x, final BlockPos y) {
            final long lx = x.asLong();
            final long ly = y.asLong();
            return lx <= ly ? new PairKey(lx, ly) : new PairKey(ly, lx);
        }

        public boolean contains(final BlockPos pos) {
            final long l = pos.asLong();
            return this.a == l || this.b == l;
        }

        public BlockPos first() {
            return BlockPos.fromLong(this.a);
        }

        public BlockPos second() {
            return BlockPos.fromLong(this.b);
        }
    }

    public static final class Piece {
        final float[] boxes;
        final RopeConfig config;

        Piece(final float[] boxes, final RopeConfig config) {
            this.boxes = boxes == null ? new float[0] : boxes;
            this.config = config == null ? new RopeConfig() : config.copy();
        }
    }

    private final Map<PairKey, Piece> pieces = new LinkedHashMap<>();
    private VoxelShape shape = VoxelShapes.empty();
    private VoxelShape collisionShape = VoxelShapes.empty();
    private boolean shapeDirty = true;

    public RopeSegmentBlockEntity(final BlockPos pos, final BlockState state) {
        super(RopeFenceBlocks.segmentEntityType(), pos, state == null ? Blocks.AIR.getDefaultState() : state);
    }

    public synchronized VoxelShape shape() {
        if (this.shapeDirty) {
            VoxelShape out = VoxelShapes.empty();
            VoxelShape col = VoxelShapes.empty();
            for (final Piece piece : this.pieces.values()) {
                out = VoxelShapes.union(out, RopeCollision.fromBoxes(piece.boxes));

                for (int i = 0; i + 5 < piece.boxes.length; i += 6) {
                    final float y0 = piece.boxes[i + 1];
                    final float y1 = Math.max(piece.boxes[i + 4], 0.5F);
                    col = VoxelShapes.union(col, VoxelShapes.cuboid(
                            piece.boxes[i], y0, piece.boxes[i + 2],
                            piece.boxes[i + 3], y1, piece.boxes[i + 5]));
                }
            }
            this.shape = out;
            this.collisionShape = col;
            this.shapeDirty = false;
        }
        return this.shape;
    }

    public synchronized VoxelShape collisionShape() {
        shape();
        return this.collisionShape;
    }

    public synchronized boolean putPiece(final PairKey key, final float[] boxes, final RopeConfig config) {
        final float[] nextBoxes = boxes == null ? new float[0] : boxes;
        final RopeConfig nextConfig = config == null ? new RopeConfig() : config.copy();
        final Piece old = this.pieces.get(key);
        if (old != null && Arrays.equals(old.boxes, nextBoxes) && sameConfig(old.config, nextConfig)) {
            return false;
        }
        this.pieces.put(key, new Piece(nextBoxes, nextConfig));
        this.shapeDirty = true;
        return true;
    }

    public synchronized boolean removePiece(final PairKey key) {
        if (this.pieces.remove(key) != null) {
            this.shapeDirty = true;
            return true;
        }
        return false;
    }

    public synchronized boolean isEmpty() {
        return this.pieces.isEmpty();
    }

    public synchronized List<PairKey> keys() {
        return new ArrayList<>(this.pieces.keySet());
    }

    public synchronized RopeConfig configOf(final PairKey key) {
        final Piece piece = this.pieces.get(key);
        return piece == null ? new RopeConfig() : piece.config.copy();
    }

    public void syncToClient() {
        this.markDirty();
        final World world = this.world;
        if (world == null || world.isClient) {
            return;
        }
        if (world instanceof net.minecraft.server.world.ServerWorld serverWorld) {

            serverWorld.getChunkManager().markForUpdate(this.pos);
        } else {
            final BlockState state = world.getBlockState(this.pos);
            world.updateListeners(this.pos, state, state, net.minecraft.block.Block.NOTIFY_LISTENERS);
        }
    }

    private static boolean sameConfig(final RopeConfig x, final RopeConfig y) {
        return x != null && y != null
                && x.color == y.color
                && Double.compare(x.iconWidth, y.iconWidth) == 0
                && Double.compare(x.iconHeight, y.iconHeight) == 0
                && Double.compare(x.spacing, y.spacing) == 0
                && Double.compare(x.sag, y.sag) == 0
                && x.lockAspect == y.lockAspect
                && (x.icon == null ? "" : x.icon).equals(y.icon == null ? "" : y.icon)
                && (x.iconUrl == null ? "" : x.iconUrl).equals(y.iconUrl == null ? "" : y.iconUrl);
    }

    @Override
    public void setWorld(final World world) {
        super.setWorld(world);
        if (world != null && !world.isClient) {
            RopeSegmentManager.onSegmentLoaded(world, this.pos, this);
        }
    }

    @Override
    public void markRemoved() {
        super.markRemoved();
        final World world = this.world;
        if (world != null && !world.isClient) {
            RopeSegmentManager.onSegmentRemoved(world, this.pos);
        }
    }

    private static NbtList floatsToList(final float[] values) {
        final NbtList list = new NbtList();
        if (values != null) {
            for (final float value : values) {
                list.add(net.minecraft.nbt.NbtFloat.of(value));
            }
        }
        return list;
    }

    private static float[] listToFloats(final NbtList list) {
        if (list == null || list.isEmpty()) {
            return new float[0];
        }
        final float[] out = new float[list.size()];
        for (int i = 0; i < out.length; i++) {
            out[i] = list.getFloat(i);
        }
        return out;
    }

    @Override
    public void writeNbt(final NbtCompound nbt) {
        super.writeNbt(nbt);
        final NbtList list = new NbtList();
        synchronized (this) {
            for (final Map.Entry<PairKey, Piece> entry : this.pieces.entrySet()) {
                final NbtCompound child = new NbtCompound();
                child.putLong(TAG_A, entry.getKey().a());
                child.putLong(TAG_B, entry.getKey().b());
                child.put(TAG_BOXES, floatsToList(entry.getValue().boxes));
                final NbtCompound cfg = new NbtCompound();
                entry.getValue().config.writeNbt(cfg);
                child.put(TAG_CONFIG, cfg);
                list.add(child);
            }
        }
        nbt.put(TAG_ROPES, list);
    }

    @Override
    public void readNbt(final NbtCompound nbt) {
        super.readNbt(nbt);
        synchronized (this) {
            this.pieces.clear();
            final NbtList list = nbt.getList(TAG_ROPES, NbtElement.COMPOUND_TYPE);
            for (int i = 0; i < list.size(); i++) {
                final NbtCompound child = list.getCompound(i);
                final PairKey key = new PairKey(child.getLong(TAG_A), child.getLong(TAG_B));
                final float[] boxes = listToFloats(child.getList(TAG_BOXES, NbtElement.FLOAT_TYPE));
                final RopeConfig cfg = child.contains(TAG_CONFIG, NbtElement.COMPOUND_TYPE)
                        ? RopeConfig.readNbt(child.getCompound(TAG_CONFIG))
                        : new RopeConfig();
                this.pieces.put(key, new Piece(boxes, cfg));
            }
            this.shapeDirty = true;
        }
        if (this.world != null && !this.world.isClient) {
            RopeSegmentManager.onSegmentLoaded(this.world, this.pos, this);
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
