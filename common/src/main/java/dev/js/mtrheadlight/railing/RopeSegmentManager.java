package dev.js.mtrheadlight.railing;

import java.lang.ref.WeakReference;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;

import dev.js.mtrheadlight.LteLog;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.World;
import net.minecraft.world.chunk.ChunkStatus;
import net.minecraft.world.chunk.WorldChunk;

public final class RopeSegmentManager {

    private static final Map<World, WorldState> WORLDS = new WeakHashMap<>();

    private static final int ORPHAN_CHECKS_PER_TICK = 16;

    private static boolean loggedError;

    private static int sweepCounter;

    private static final class WorldState {
        final WeakReference<World> worldRef;

        final Set<BlockPos> nodes = ConcurrentHashMap.newKeySet();

        final Set<BlockPos> pendingNodes = ConcurrentHashMap.newKeySet();

        final Map<RopeSegmentBlockEntity.PairKey, Set<BlockPos>> pairCells = new ConcurrentHashMap<>();

        final Deque<BlockPos> orphanQueue = new ArrayDeque<>();
        final Set<BlockPos> orphanQueued = new HashSet<>();

        WorldState(final World world) {
            this.worldRef = new WeakReference<>(world);
        }
    }

    private RopeSegmentManager() {
    }

    public static void onLinksChanged(final World world, final BlockPos pos) {
        if (world == null || world.isClient || pos == null) {
            return;
        }
        final WorldState st = state(world);
        final BlockPos immutable = pos.toImmutable();
        st.nodes.add(immutable);
        st.pendingNodes.add(immutable);
    }

    public static void onNodeRemoved(final World world, final BlockPos pos) {
        if (world == null || world.isClient || pos == null) {
            return;
        }
        final WorldState st = state(world);
        st.pendingNodes.add(pos.toImmutable());
    }

    public static void onSegmentLoaded(final World world, final BlockPos pos,
                                       final RopeSegmentBlockEntity be) {
        if (world == null || world.isClient || pos == null || be == null) {
            return;
        }
        final WorldState st = state(world);
        final BlockPos immutable = pos.toImmutable();
        for (final RopeSegmentBlockEntity.PairKey key : be.keys()) {
            st.pairCells.computeIfAbsent(key, k -> ConcurrentHashMap.newKeySet()).add(immutable);
        }
        queueOrphan(st, immutable);
    }

    public static void onSegmentRemoved(final World world, final BlockPos pos) {
        if (world == null || world.isClient || pos == null) {
            return;
        }
        final WorldState st = stateIfPresent(world);
        if (st == null) {
            return;
        }
        synchronized (st) {
            st.orphanQueued.remove(pos);
            st.orphanQueue.remove(pos);
        }
    }

    public static void onChunkLoad(final World world, final WorldChunk chunk) {
        if (world == null || world.isClient || chunk == null) {
            return;
        }
        final WorldState st = stateIfPresent(world);
        if (st == null || st.nodes.isEmpty()) {
            return;
        }
        final ChunkPos cp = chunk.getPos();
        for (final BlockPos node : new ArrayList<>(st.nodes)) {
            if (node == null) {
                continue;
            }
            final int nx = node.getX();
            final int nz = node.getZ();
            if ((nx >> 4) == cp.x && (nz >> 4) == cp.z) {
                st.pendingNodes.add(node.toImmutable());
                continue;
            }
            if (!chunkReady(world, node)) {
                continue;
            }
            if (!(world.getBlockEntity(node) instanceof RopeFenceBlockEntity be)) {
                continue;
            }
            for (final BlockPos peer : be.links()) {
                if (peer == null) {
                    continue;
                }
                final int minX = (Math.min(nx, peer.getX()) >> 4) - 1;
                final int maxX = (Math.max(nx, peer.getX()) >> 4) + 1;
                final int minZ = (Math.min(nz, peer.getZ()) >> 4) - 1;
                final int maxZ = (Math.max(nz, peer.getZ()) >> 4) + 1;
                if (cp.x >= minX && cp.x <= maxX && cp.z >= minZ && cp.z <= maxZ) {
                    st.pendingNodes.add(node.toImmutable());
                    break;
                }
            }
        }
    }

    public static void tick() {
        final List<Map.Entry<World, WorldState>> snapshot;
        synchronized (WORLDS) {
            if (WORLDS.isEmpty()) {
                return;
            }
            snapshot = new ArrayList<>(WORLDS.entrySet());
        }
        for (final Map.Entry<World, WorldState> entry : snapshot) {
            final World world = entry.getKey();
            final WorldState st = entry.getValue();
            if (world == null || world.isClient) {
                continue;
            }

            if (world instanceof ServerWorld serverWorld) {
                final var srv = serverWorld.getServer();
                if (srv == null || srv.isStopped()) {
                    continue;
                }
            }
            if (++sweepCounter % 60 == 0 && !st.nodes.isEmpty()) {
                for (final BlockPos node : new ArrayList<>(st.nodes)) {
                    if (node != null && chunkReady(world, node)) {
                        st.pendingNodes.add(node.toImmutable());
                    }
                }
            }
            if (!st.pendingNodes.isEmpty()) {
                for (final BlockPos node : new ArrayList<>(st.pendingNodes)) {
                    if (!st.pendingNodes.remove(node)) {
                        continue;
                    }
                    if (!chunkReady(world, node)) {
                        st.pendingNodes.add(node);
                        continue;
                    }
                    try {
                        processNode(world, st, node);
                    } catch (final Throwable t) {
                        logError("node recompute", t);
                    }
                }
            }
            int checks = 0;
            while (checks++ < ORPHAN_CHECKS_PER_TICK) {
                final BlockPos pos;
                synchronized (st) {
                    pos = st.orphanQueue.poll();
                    if (pos != null) {
                        st.orphanQueued.remove(pos);
                    }
                }
                if (pos == null) {
                    break;
                }
                if (!chunkReady(world, pos)) {
                    continue;
                }
                try {
                    checkOrphan(world, st, pos);
                } catch (final Throwable t) {
                    logError("orphan check", t);
                }
            }
        }
    }

    private static void processNode(final World world, final WorldState st, final BlockPos node) {
        final BlockState state = world.getBlockState(node);
        if (!(state.getBlock() instanceof RopeFenceBlock)
                || !(world.getBlockEntity(node) instanceof RopeFenceBlockEntity be)) {

            st.nodes.remove(node);
            for (final RopeSegmentBlockEntity.PairKey key : new ArrayList<>(st.pairCells.keySet())) {
                if (key.contains(node)) {
                    removePair(world, st, key);
                }
            }
            return;
        }
        st.nodes.add(node.toImmutable());

        for (final RopeSegmentBlockEntity.PairKey key : new ArrayList<>(st.pairCells.keySet())) {
            if (!key.contains(node)) {
                continue;
            }
            final BlockPos a = key.first();
            final BlockPos b = key.second();
            if (!chunkReady(world, a) || !chunkReady(world, b)) {
                continue;
            }
            if (!pairAlive(world, a, b)) {
                removePair(world, st, key);
            }
        }

        final int rotationA = RopeFenceBlock.rotationOf(state);
        for (final RopeFenceBlockEntity.Link link : be.linkEntries()) {
            final BlockPos peer = link.pos();
            if (peer == null || peer.equals(node) || !be.hasLink(peer)) {
                continue;
            }
            if (!chunkReady(world, peer)) {
                continue;
            }
            final BlockState peerState = world.getBlockState(peer);
            if (!(peerState.getBlock() instanceof RopeFenceBlock)) {
                continue;
            }
            if (!(world.getBlockEntity(peer) instanceof RopeFenceBlockEntity back) || !back.hasLink(node)) {
                continue;
            }
            if (node.asLong() > peer.asLong()) {

                st.pendingNodes.add(peer.toImmutable());
                continue;
            }
            final int rotationB = RopeFenceBlock.rotationOf(peerState);
            final int[] pair = RopeFenceBlock.shortestPair(node, rotationA, peer, rotationB);
            final Vec3d from = RopeFenceBlock.connectorPoint(node, rotationA, pair[0]);
            final Vec3d to = RopeFenceBlock.connectorPoint(peer, rotationB, pair[1]);
            final double straight = from.distanceTo(to);
            if (straight < 1.0E-4D) {
                continue;
            }

            final RopeConfig cfg = link.config();
            final double sagParam = Double.isFinite(cfg.sag) && cfg.sag > 0.0D ? cfg.sag : 0.0D;
            final double sag = sagParam <= 0.0D ? 0.0D : sagParam * Math.min(1.0D, straight / 4.0D);
            final Map<BlockPos, VoxelShape> cells = RopeCollision.cellsAlong(from, to, sag);
            rebuildPair(world, st, RopeSegmentBlockEntity.PairKey.of(node, peer), node, peer, cells, cfg);
        }
    }

    private static void rebuildPair(final World world, final WorldState st,
                                    final RopeSegmentBlockEntity.PairKey key,
                                    final BlockPos a, final BlockPos b,
                                    final Map<BlockPos, VoxelShape> cells, final RopeConfig config) {
        final Set<BlockPos> target = new HashSet<>();
        for (final BlockPos cell : cells.keySet()) {
            if (cell.equals(a) || cell.equals(b)) {
                continue;
            }
            target.add(cell.toImmutable());
        }
        final Set<BlockPos> old = st.pairCells.get(key);
        if (old != null) {
            for (final BlockPos cell : new ArrayList<>(old)) {
                if (!target.contains(cell)) {
                    removePieceAt(world, st, key, cell);
                }
            }
        }
        final Set<BlockPos> placed = ConcurrentHashMap.newKeySet();
        for (final Map.Entry<BlockPos, VoxelShape> entry : cells.entrySet()) {
            final BlockPos cell = entry.getKey();
            if (cell.equals(a) || cell.equals(b)) {
                continue;
            }
            if (upsertCell(world, st, key, cell, entry.getValue(), config)) {
                placed.add(cell.toImmutable());
            } else {

                removePieceAt(world, st, key, cell);
            }
        }
        if (placed.isEmpty()) {
            st.pairCells.remove(key);
        } else {
            st.pairCells.put(key, placed);
        }
    }

    private static boolean upsertCell(final World world, final WorldState st,
                                      final RopeSegmentBlockEntity.PairKey key,
                                      final BlockPos cell, final VoxelShape shape, final RopeConfig config) {
        if (!chunkReady(world, cell)) {
            return false;
        }
        final float[] boxes = RopeCollision.toBoxes(shape);
        final BlockState cur = world.getBlockState(cell);
        if (cur.getBlock() instanceof RopeSegmentBlock) {
            if (world.getBlockEntity(cell) instanceof RopeSegmentBlockEntity be) {
                if (be.putPiece(key, boxes, config)) {
                    be.syncToClient();
                }
                return true;
            }
            return false;
        }
        if (!cur.isAir()) {
            return false;
        }
        if (!world.setBlockState(cell, RopeFenceBlocks.segmentBlock().getDefaultState(), Block.NOTIFY_ALL)) {
            return false;
        }
        if (world.getBlockEntity(cell) instanceof RopeSegmentBlockEntity be) {
            be.putPiece(key, boxes, config);
            be.syncToClient();
            return true;
        }
        return false;
    }

    private static void removePair(final World world, final WorldState st,
                                   final RopeSegmentBlockEntity.PairKey key) {
        final Set<BlockPos> cells = st.pairCells.remove(key);
        if (cells == null) {
            return;
        }
        for (final BlockPos cell : cells) {
            removeBlockPiece(world, key, cell);
        }
    }

    private static void removePieceAt(final World world, final WorldState st,
                                      final RopeSegmentBlockEntity.PairKey key, final BlockPos cell) {
        final Set<BlockPos> cells = st.pairCells.get(key);
        if (cells != null) {
            cells.remove(cell);
        }
        removeBlockPiece(world, key, cell);
    }

    private static void removeBlockPiece(final World world, final RopeSegmentBlockEntity.PairKey key,
                                         final BlockPos cell) {
        if (cell == null || !chunkReady(world, cell)) {
            return;
        }
        if (!(world.getBlockState(cell).getBlock() instanceof RopeSegmentBlock)) {
            return;
        }
        if (!(world.getBlockEntity(cell) instanceof RopeSegmentBlockEntity be)) {
            return;
        }
        if (be.removePiece(key)) {
            if (be.isEmpty()) {
                world.removeBlock(cell, false);
            } else {
                be.syncToClient();
            }
        }
    }

    private static void checkOrphan(final World world, final WorldState st, final BlockPos pos) {
        final BlockState state = world.getBlockState(pos);
        if (!(state.getBlock() instanceof RopeSegmentBlock)) {
            return;
        }
        if (!(world.getBlockEntity(pos) instanceof RopeSegmentBlockEntity be)) {
            return;
        }
        boolean requeue = false;
        boolean changed = false;
        for (final RopeSegmentBlockEntity.PairKey key : be.keys()) {
            final BlockPos a = key.first();
            final BlockPos b = key.second();
            if (!chunkReady(world, a) || !chunkReady(world, b)) {
                requeue = true;
                continue;
            }
            if (pairAlive(world, a, b)) {
                continue;
            }
            if (be.removePiece(key)) {
                changed = true;
                final Set<BlockPos> cells = st.pairCells.get(key);
                if (cells != null) {
                    cells.remove(pos);
                    if (cells.isEmpty()) {
                        st.pairCells.remove(key, cells);
                    }
                }
            }
        }
        if (be.isEmpty()) {
            world.removeBlock(pos, false);
        } else if (changed) {
            be.syncToClient();
        }
        if (requeue) {
            queueOrphan(st, pos);
        }
    }

    private static boolean pairAlive(final World world, final BlockPos a, final BlockPos b) {
        final BlockState sa = world.getBlockState(a);
        final BlockState sb = world.getBlockState(b);
        if (!(sa.getBlock() instanceof RopeFenceBlock) || !(sb.getBlock() instanceof RopeFenceBlock)) {
            return false;
        }
        return world.getBlockEntity(a) instanceof RopeFenceBlockEntity ba && ba.hasLink(b)
                && world.getBlockEntity(b) instanceof RopeFenceBlockEntity bb && bb.hasLink(a);
    }

    private static void queueOrphan(final WorldState st, final BlockPos pos) {
        synchronized (st) {
            if (st.orphanQueued.add(pos)) {
                st.orphanQueue.add(pos);
            }
        }
    }

    private static WorldState state(final World world) {
        synchronized (WORLDS) {
            WorldState st = WORLDS.get(world);
            if (st == null) {
                st = new WorldState(world);
                WORLDS.put(world, st);
            }
            return st;
        }
    }

    private static WorldState stateIfPresent(final World world) {
        synchronized (WORLDS) {
            return WORLDS.get(world);
        }
    }

    public static void clearAll() {
        synchronized (WORLDS) {
            WORLDS.clear();
        }
    }

    private static boolean chunkReady(final World world, final BlockPos pos) {
        final int cx = pos.getX() >> 4;
        final int cz = pos.getZ() >> 4;
        if (world instanceof ServerWorld serverWorld) {
            return serverWorld.getChunk(cx, cz, ChunkStatus.FULL, false) != null;
        }
        return world.getChunk(cx, cz) != null;
    }

    private static void logError(final String what, final Throwable t) {
        if (!loggedError) {
            loggedError = true;
            LteLog.LOGGER.warn("[lte] rope segment manager: {} failed", what, t);
        }
    }
}
