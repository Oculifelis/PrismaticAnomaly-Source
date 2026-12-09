package com.oculifelis.prismaticanomaly.entity.spell;

import com.oculifelis.prismaticanomaly.registry.ModEntities;
import com.oculifelis.prismaticanomaly.registry.ModParticles;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * One translucent copy of the caster that walks beside them while Chromatic Echo lasts.
 * The server only keeps it beside its owner; all copying of actions runs through
 * {@link com.oculifelis.prismaticanomaly.spell.echo.ChromaticEchoManager}. On the client it
 * borrows the owner's gear, pose and swing so it always looks like a live copy.
 */
public class ChromaticEchoEntity extends LivingEntity {
    public static final double SIDE_OFFSET = 1.6D;

    private static final EntityDataAccessor<Integer> DATA_OWNER_ID = SynchedEntityData.defineId(ChromaticEchoEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Byte> DATA_SIDE = SynchedEntityData.defineId(ChromaticEchoEntity.class, EntityDataSerializers.BYTE);

    private static final NonNullList<ItemStack> NO_ARMOR = NonNullList.withSize(4, ItemStack.EMPTY);

    @Nullable private UUID ownerUuid;
    private int lifetime = 300;

    public ChromaticEchoEntity(EntityType<? extends ChromaticEchoEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
        this.setInvulnerable(true);
    }

    public ChromaticEchoEntity(Level level, Player owner, int side, int lifetime) {
        this(ModEntities.CHROMATIC_ECHO.get(), level);
        this.ownerUuid = owner.getUUID();
        this.entityData.set(DATA_OWNER_ID, owner.getId());
        this.entityData.set(DATA_SIDE, (byte) (side < 0 ? -1 : 1));
        this.lifetime = lifetime;
        Vec3 pos = anchor(owner, getSide(), owner.yBodyRot);
        this.moveTo(pos.x, pos.y, pos.z, owner.getYRot(), owner.getXRot());
        this.yBodyRot = owner.yBodyRot;
        this.yHeadRot = owner.yHeadRot;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return LivingEntity.createLivingAttributes();
    }

    /** Position beside the owner: {@code side} -1 is the owner's left, +1 the right. */
    public static Vec3 anchor(Entity owner, int side, float yawDegrees) {
        float yaw = yawDegrees * Mth.DEG_TO_RAD;
        double rx = -Mth.cos(yaw);
        double rz = -Mth.sin(yaw);
        return owner.position().add(rx * SIDE_OFFSET * side, 0.0D, rz * SIDE_OFFSET * side);
    }

    public static Vec3 anchor(double ox, double oy, double oz, int side, float yawDegrees) {
        float yaw = yawDegrees * Mth.DEG_TO_RAD;
        return new Vec3(ox - Mth.cos(yaw) * SIDE_OFFSET * side, oy, oz - Mth.sin(yaw) * SIDE_OFFSET * side);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_OWNER_ID, -1);
        builder.define(DATA_SIDE, (byte) 1);
    }

    public int getSide() {
        return this.entityData.get(DATA_SIDE) < 0 ? -1 : 1;
    }

    @Nullable
    public UUID getOwnerUuid() {
        return ownerUuid;
    }

    @Nullable
    public Player getOwner() {
        if (level().isClientSide) {
            Entity e = level().getEntity(this.entityData.get(DATA_OWNER_ID));
            return e instanceof Player p ? p : null;
        }
        return ownerUuid == null ? null : level().getPlayerByUUID(ownerUuid);
    }

    @Override
    public void tick() {
        super.tick();
        Player owner = getOwner();
        if (level().isClientSide) {
            if (owner != null) {
                followOnClient(owner);
            }
            return;
        }
        if (owner == null || !owner.isAlive() || owner.isRemoved() || owner.level() != level() || tickCount >= lifetime) {
            discard();
            return;
        }
        Vec3 pos = anchor(owner, getSide(), owner.yBodyRot);
        this.setPos(pos.x, pos.y, pos.z);
        this.setYRot(owner.getYRot());
        this.setXRot(owner.getXRot());
        this.yBodyRot = owner.yBodyRot;
        this.yHeadRot = owner.yHeadRot;
        this.setDeltaMovement(Vec3.ZERO);
    }

    private void followOnClient(Player owner) {
        this.yBodyRotO = owner.yBodyRotO;
        this.yBodyRot = owner.yBodyRot;
        this.yHeadRotO = owner.yHeadRotO;
        this.yHeadRot = owner.yHeadRot;
        this.xRotO = owner.xRotO;
        this.setXRot(owner.getXRot());
        this.yRotO = owner.yRotO;
        this.setYRot(owner.getYRot());
        this.swingingArm = owner.swingingArm;

        double dx = owner.getX() - owner.xo;
        double dz = owner.getZ() - owner.zo;
        float moved = (float) Math.sqrt(dx * dx + dz * dz);
        this.walkAnimation.update(Math.min(moved * 4.0F, 1.0F), 0.4F);

        if (moved > 0.02F && random.nextFloat() < 0.7F) {
            Vec3 at = anchor(owner, getSide(), owner.yBodyRot);
            float phase = (tickCount * 0.04F + random.nextFloat() * 0.3F) % 1.0F;
            int rgb = Mth.hsvToRgb(phase, 0.75F, 1.0F);
            Vector3f color = new Vector3f(((rgb >> 16) & 0xFF) / 255.0F, ((rgb >> 8) & 0xFF) / 255.0F, (rgb & 0xFF) / 255.0F);
            double px = at.x + (random.nextDouble() - 0.5D) * 0.5D;
            double py = at.y + random.nextDouble() * 1.7D;
            double pz = at.z + (random.nextDouble() - 0.5D) * 0.5D;
            level().addParticle(new DustParticleOptions(color, 0.7F), px, py, pz, 0.0D, 0.01D, 0.0D);
            if (random.nextFloat() < 0.15F) {
                level().addParticle(ModParticles.STAR_SPARK.get(), px, py, pz, 0.0D, 0.02D, 0.0D);
            }
        }
    }

    /** On the client the echo wears and holds whatever its owner does right now. */
    @Override
    public ItemStack getItemBySlot(EquipmentSlot slot) {
        if (level().isClientSide) {
            Player owner = getOwner();
            if (owner != null) {
                return owner.getItemBySlot(slot);
            }
        }
        return ItemStack.EMPTY;
    }

    @Override
    public void setItemSlot(EquipmentSlot slot, ItemStack stack) {
    }

    @Override
    public Iterable<ItemStack> getArmorSlots() {
        if (level().isClientSide) {
            Player owner = getOwner();
            if (owner != null) {
                return owner.getArmorSlots();
            }
        }
        return NO_ARMOR;
    }

    @Override
    public HumanoidArm getMainArm() {
        Player owner = getOwner();
        return owner != null ? owner.getMainArm() : HumanoidArm.RIGHT;
    }

    @Override
    public float getAttackAnim(float partialTick) {
        if (level().isClientSide) {
            Player owner = getOwner();
            if (owner != null) {
                return owner.getAttackAnim(partialTick);
            }
        }
        return super.getAttackAnim(partialTick);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return true;
    }

    @Override
    public boolean attackable() {
        return false;
    }

    @Override
    public boolean canBeSeenAsEnemy() {
        return false;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean canBeCollidedWith() {
        return false;
    }

    @Override
    protected void doPush(Entity entity) {
    }

    @Override
    protected void pushEntities() {
    }

    @Override
    public PushReaction getPistonPushReaction() {
        return PushReaction.IGNORE;
    }

    @Override
    public boolean isAffectedByPotions() {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean shouldShowName() {
        return false;
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

}
