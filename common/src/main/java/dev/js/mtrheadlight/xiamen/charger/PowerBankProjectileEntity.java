
package dev.js.mtrheadlight.xiamen.charger;

import net.minecraft.block.AbstractFireBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.FlyingItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.projectile.thrown.ThrownEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import dev.js.mtrheadlight.bind.MtrBalance;

public class PowerBankProjectileEntity extends ThrownEntity implements FlyingItemEntity {

    public static final double BLAST_RADIUS = 2.0D;

    public static final float BLAST_DAMAGE = 2.0F;

    private ItemStack stack = ItemStack.EMPTY;

    private boolean detonated;

    public PowerBankProjectileEntity(final EntityType<? extends PowerBankProjectileEntity> type,
                                     final World world) {
        super(type, world);
    }

    public PowerBankProjectileEntity(final World world, final LivingEntity owner) {
        super(ChargerObjects.projectileType(), owner, world);
    }

    public void setItem(final ItemStack stack) {
        this.stack = stack.copyWithCount(1);
    }

    @Override
    protected void initDataTracker() {
    }

    @Override
    public ItemStack getStack() {
        return this.stack.isEmpty() ? new ItemStack(ChargerObjects.powerBankItem()) : this.stack;
    }

    @Override
    protected void onEntityHit(final EntityHitResult result) {
        super.onEntityHit(result);
        if (!this.getWorld().isClient) {
            this.detonate();
        }
    }

    @Override
    protected void onCollision(final HitResult hit) {
        super.onCollision(hit);
        if (!this.getWorld().isClient) {
            this.detonate();
        }
    }

    private void detonate() {
        if (this.detonated) {
            return;
        }
        this.detonated = true;

        final World world = this.getWorld();
        final Vec3d at = this.getPos();

        if (world instanceof ServerWorld server) {

            settleThrow(server);

            server.spawnParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            server.spawnParticles(ParticleTypes.FLAME, at.x, at.y + 0.05D, at.z, 20, 0.4D, 0.15D, 0.4D, 0.02D);
            server.spawnParticles(ParticleTypes.SMOKE, at.x, at.y + 0.1D, at.z, 8, 0.35D, 0.1D, 0.35D, 0.01D);
            world.playSound(null, at.x, at.y, at.z, SoundEvents.ENTITY_GENERIC_EXPLODE,
                    SoundCategory.PLAYERS, 0.7F, 1.5F);

            igniteLandingTile(server, BlockPos.ofFloored(at.x, at.y, at.z));

            if (dev.js.mtrheadlight.dashboard.DashboardCache.live().powerBankExplode()) {
                server.createExplosion(this, at.x, at.y, at.z, 2.0F, false,
                        World.ExplosionSourceType.TNT);
            }
        }

        final Box box = this.getBoundingBox().expand(BLAST_RADIUS);
        final Entity owner = this.getOwner();
        final double radiusSquared = BLAST_RADIUS * BLAST_RADIUS;
        for (final Entity entity : world.getOtherEntities(this, box)) {
            if (entity == owner || entity == this) {
                continue;
            }
            if (!(entity instanceof LivingEntity living)) {
                continue;
            }
            if (entity.squaredDistanceTo(at) > radiusSquared) {
                continue;
            }
            living.damage(world.getDamageSources().thrown(this, owner), BLAST_DAMAGE);
        }

        this.discard();
    }

    private void settleThrow(final ServerWorld server) {
        final ItemStack stack = this.stack;
        if (stack.isEmpty() || !(stack.getItem() instanceof PowerBankItem)) {
            return;
        }

        PowerBankItem.markDamaged(stack);
        if (!PowerBankItem.isRented(stack) || PowerBankItem.isOverdueSettled(stack)) {
            return;
        }
        final Entity owner = this.getOwner();
        if (!(owner instanceof ServerPlayerEntity player)) {
            return;
        }
        final int fee = PowerBankItem.buyoutFee();
        final int before = MtrBalance.get(server, player);
        if (before < fee) {
            player.sendMessage(Text.translatable("message.mtrlte.charger.thrown_no_money", fee, before)
                    .formatted(Formatting.RED), false);
            return;
        }
        final int after = MtrBalance.add(server, player, -fee);
        if (after != before - fee) {
            player.sendMessage(Text.translatable("message.mtrlte.charger.thrown_no_money", fee, before)
                    .formatted(Formatting.RED), false);
            return;
        }
        PowerBankItem.markOverdueSettled(stack);
        player.sendMessage(Text.translatable("message.mtrlte.charger.thrown_damaged", fee, after)
                .formatted(Formatting.RED), false);
    }

    private static void igniteLandingTile(final ServerWorld world, final BlockPos landing) {
        for (final BlockPos candidate : new BlockPos[] {landing, landing.down(), landing.up()}) {
            if (ignite(world, candidate)) {
                return;
            }
        }
    }

    private static boolean ignite(final ServerWorld world, final BlockPos pos) {
        final BlockState current = world.getBlockState(pos);
        if (!current.isAir() && !current.isReplaceable()) {
            return false;
        }
        if (!Blocks.FIRE.getDefaultState().canPlaceAt(world, pos)) {
            return false;
        }
        return world.setBlockState(pos, AbstractFireBlock.getState(world, pos), Block.NOTIFY_ALL);
    }

    @Override
    public void writeCustomDataToNbt(final net.minecraft.nbt.NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        if (!this.stack.isEmpty()) {
            nbt.put("Item", this.stack.writeNbt(new net.minecraft.nbt.NbtCompound()));
        }
    }

    @Override
    public void readCustomDataFromNbt(final net.minecraft.nbt.NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        if (nbt.contains("Item")) {
            this.stack = ItemStack.fromNbt(nbt.getCompound("Item"));
        }
    }
}
