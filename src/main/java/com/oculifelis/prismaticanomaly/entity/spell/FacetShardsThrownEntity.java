package com.oculifelis.prismaticanomaly.entity.spell;

import com.fundamentum.thrown.ThrownStats;
import com.fundamentum.thrown.ThrownWeapon;
import com.fundamentum.thrown.ThrownWeapons;
import com.oculifelis.prismaticanomaly.datamap.PrismaticGearData;
import com.oculifelis.prismaticanomaly.registry.ModEntities;
import com.oculifelis.prismaticanomaly.registry.ModItems;
import com.oculifelis.prismaticanomaly.registry.ModParticles;
import com.oculifelis.prismaticanomaly.spell.PrismaticSynergyHandler;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A thrown Facet Shard. On its first hit it splits into smaller shards that fly on in a fan and can hit more targets.
 * The split pieces never drop as items.
 */
public class FacetShardsThrownEntity extends ThrownWeapon {
    private boolean split;
    private int excluded = -1;

    public FacetShardsThrownEntity(EntityType<? extends FacetShardsThrownEntity> type, Level level) {
        super(type, level);
    }

    public FacetShardsThrownEntity(Level level, ItemStack stack) {
        this(ModEntities.FACET_SHARDS_THROWN.get(), level);
        setItem(stack);
    }

    /** A split piece: smaller, never picked up. */
    public boolean isSplit() {
        return split;
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.FACET_SHARDS.get();
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        return target.getId() != excluded && super.canHitEntity(target);
    }

    @Override
    protected void onStrike(ServerLevel level, Entity target, boolean hurt) {
        if (hurt && target instanceof LivingEntity victim) PrismaticSynergyHandler.applyRefraction(victim, 130, 1);
        if (split || !(getOwner() instanceof LivingEntity thrower)) return;
        PrismaticGearData gear = PrismaticGearData.of(getItem());
        int count = gear.shardSplitCount();
        if (count <= 0) return;
        Vec3 motion = getDeltaMovement();
        Vec3 dir = motion.lengthSqr() < 1.0E-4 ? thrower.getViewVector(1.0F) : motion.normalize();
        double speed = Math.max(0.8, stats().throwSpeed() * 0.8);
        ThrownStats base = stats();
        ThrownStats pieceStats = new ThrownStats(speed, base.gravity(), 0, base.damage() * gear.shardSplitDamageShare(),
                base.damageMultiplier(), false, true, true, 30, null);
        double fan = Math.toRadians(gear.shardFanDegrees());
        for (int i = 0; i < count; i++) {
            double t = count == 1 ? 0 : (i / (double) (count - 1) - 0.5);
            Vec3 aim = dir.yRot((float) (t * fan));
            FacetShardsThrownEntity piece = new FacetShardsThrownEntity(level, getItem().copyWithCount(1));
            piece.launch(thrower, piece.getItem(), pieceStats, ThrownWeapons.NO_SLOT);
            piece.split = true;
            piece.pickup = false;
            piece.excluded = target.getId();
            piece.setPos(getX(), getY(), getZ());
            piece.shoot(aim.x, aim.y, aim.z, (float) speed, 0.0F);
            level.addFreshEntity(piece);
        }
        level.sendParticles(ModParticles.RAINBOW_SPARK.get(), getX(), getY(), getZ(), 10, 0.2, 0.2, 0.2, 0.15);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 0.9F, 1.3F);
    }

    @Override
    protected void drop(ServerLevel level) {
        if (split) discard();
        else super.drop(level);
    }

    @Override
    protected void onBreak(ServerLevel level) {
        level.sendParticles(ModParticles.RAINBOW_SPARK.get(), getX(), getY(), getZ(), 4, 0.1, 0.1, 0.1, 0.05);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 0.4F, 1.6F);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Split", split);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        split = tag.getBoolean("Split");
        if (split) pickup = false;
    }
}
