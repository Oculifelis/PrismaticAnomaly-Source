package com.oculifelis.prismaticanomaly.entity.spell;

import com.oculifelis.prismaticanomaly.registry.ModEntities;
import com.oculifelis.prismaticanomaly.registry.ModParticles;
import com.oculifelis.prismaticanomaly.registry.ModSpells;
import com.oculifelis.prismaticanomaly.spell.PrismaticSynergyHandler;
import io.redspace.ironsspellbooks.damage.DamageSources;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;

/**
 * Shard hail: five tall rainbow glass panes rise in a ring around the target, slam inward to crush it,
 * then shatter. Glass shards rain over the area for two seconds, each one hurting the mobs it lands on.
 */
public class PrismCrushEntity extends Entity {
    public static final int PANES = 5;
    /** Panes finish rising. */
    public static final int RISE_TICK = 14;
    /** Panes meet in the middle and shatter. */
    public static final int SHATTER_TICK = 20;
    public static final int SHARDS = 20;
    /** A new shard starts falling every this many ticks after the shatter. */
    public static final int SHARD_GAP = 2;
    /** Ticks each shard takes to fall. */
    public static final int SHARD_FALL = 8;
    public static final float SHARD_HEIGHT = 7.0F;
    public static final float RING_RADIUS = 2.6F;
    public static final float HAIL_RADIUS = 3.6F;
    public static final int END_TICK = SHATTER_TICK + 2 + SHARDS * SHARD_GAP + SHARD_FALL + 6;

    private static final float CRUSH_RADIUS = 2.2F;
    private static final float SHARD_HIT_RADIUS = 1.3F;
    private static final int[] RAINBOW = {0xFF5A6A, 0xFFB04A, 0xFFF06A, 0x62F07A, 0x5AD8FF, 0x5A8AFF, 0xC070FF};

    private float damage = 20.0F;
    @Nullable private UUID ownerUuid;

    public PrismCrushEntity(EntityType<? extends PrismCrushEntity> type, Level level) {
        super(type, level);
        this.noCulling = true;
    }

    public PrismCrushEntity(Level level, LivingEntity owner, float damage) {
        this(ModEntities.PRISM_CRUSH.get(), level);
        this.ownerUuid = owner.getUUID();
        this.damage = damage;
    }

    /** Landing offset of shard {@code k}; the same on client and server because both share the entity id. */
    public static Vec3 shardOffset(int entityId, int k) {
        long h = (entityId * 0x9E3779B97F4A7C15L) ^ (k * 0xC2B2AE3D27D4EB4FL);
        h ^= h >>> 29;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 32;
        double ang = ((h & 0xFFFF) / 65535.0) * Math.PI * 2.0;
        double rad = Math.sqrt(((h >>> 16) & 0xFFFF) / 65535.0) * HAIL_RADIUS;
        return new Vec3(Math.cos(ang) * rad, 0.0, Math.sin(ang) * rad);
    }

    public static int shardStart(int k) { return SHATTER_TICK + 2 + k * SHARD_GAP; }

    public static int shardLand(int k) { return shardStart(k) + SHARD_FALL; }

    public static int rainbow(int i) { return RAINBOW[Math.floorMod(i, RAINBOW.length)]; }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel sl)) return;
        LivingEntity owner = ownerUuid != null && sl.getEntity(ownerUuid) instanceof LivingEntity le ? le : null;

        if (tickCount == 1) {
            sl.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 2.0F, 0.7F);
            sl.playSound(null, getX(), getY(), getZ(), SoundEvents.GRINDSTONE_USE, SoundSource.PLAYERS, 0.8F, 0.8F);
        }
        if (tickCount < RISE_TICK && tickCount % 3 == 0) {
            sl.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_CLUSTER_PLACE, SoundSource.PLAYERS, 1.4F, 0.6F + tickCount * 0.04F);
            for (int i = 0; i < PANES; i++) {
                double a = Math.PI * 2.0 * i / PANES;
                sl.sendParticles(glitter(i + tickCount), getX() + Math.cos(a) * RING_RADIUS, getY() + 0.2, getZ() + Math.sin(a) * RING_RADIUS,
                        2, 0.3, 0.1, 0.3, 0.0);
            }
        }
        if (tickCount >= RISE_TICK && tickCount < SHATTER_TICK) {
            // Panes close in and drag caught mobs toward the middle.
            for (LivingEntity v : targets(sl, owner, getX(), getZ(), RING_RADIUS + 0.6F)) {
                Vec3 pull = position().subtract(v.position()).multiply(1, 0, 1);
                if (pull.lengthSqr() > 0.04) {
                    pull = pull.normalize().scale(0.22);
                    v.setDeltaMovement(v.getDeltaMovement().multiply(0.5, 1.0, 0.5).add(pull.x, 0, pull.z));
                    v.hurtMarked = true;
                }
            }
            if (tickCount == RISE_TICK) {
                sl.playSound(null, getX(), getY() + 1.0, getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 2.0F, 0.6F);
            }
        } else if (tickCount == SHATTER_TICK) {
            shatter(sl, owner);
        }

        for (int k = 0; k < SHARDS; k++) {
            if (tickCount == shardLand(k)) landShard(sl, owner, k);
        }
        if (tickCount > SHATTER_TICK && tickCount < shardLand(SHARDS - 1) && tickCount % 2 == 0) {
            // Glitter drifting down through the whole area while the hail falls.
            for (int i = 0; i < 4; i++) {
                sl.sendParticles(glitter(tickCount + i), getX() + (random.nextDouble() - 0.5) * HAIL_RADIUS * 2.0,
                        getY() + 1.0 + random.nextDouble() * 5.0, getZ() + (random.nextDouble() - 0.5) * HAIL_RADIUS * 2.0,
                        1, 0.1, 0.1, 0.1, 0.0);
            }
            sl.sendParticles(ModParticles.STAR_SPARK.get(), getX(), getY() + 3.0, getZ(), 2, HAIL_RADIUS * 0.6, 1.5, HAIL_RADIUS * 0.6, 0.02);
        }
        if (tickCount >= END_TICK) discard();
    }

    private void shatter(ServerLevel sl, @Nullable LivingEntity owner) {
        sl.playSound(null, getX(), getY() + 1.5, getZ(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 3.0F, 0.7F);
        sl.playSound(null, getX(), getY() + 1.5, getZ(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 2.5F, 1.1F);
        sl.playSound(null, getX(), getY() + 1.5, getZ(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 2.5F, 0.8F);
        for (int i = 0; i < PANES; i++) {
            BlockParticleOption glass = new BlockParticleOption(ParticleTypes.BLOCK, paneGlass(i).defaultBlockState());
            sl.sendParticles(glass, getX(), getY() + 1.6, getZ(), 18, 0.7, 1.2, 0.7, 0.25);
        }
        for (int i = 0; i < 40; i++) {
            sl.sendParticles(glitter(i), getX(), getY() + 1.6, getZ(), 1, 1.2, 1.2, 1.2, 0.0);
        }
        sl.sendParticles(ModParticles.STAR_SPARK.get(), getX(), getY() + 1.6, getZ(), 40, 0.4, 0.8, 0.4, 0.5);
        for (LivingEntity v : targets(sl, owner, getX(), getZ(), CRUSH_RADIUS)) {
            hit(v, owner, damage * 0.6F);
            if (owner != null) PrismaticSynergyHandler.applyRefraction(v, 100, 1);
        }
    }

    private void landShard(ServerLevel sl, @Nullable LivingEntity owner, int k) {
        Vec3 o = shardOffset(getId(), k);
        double x = getX() + o.x, z = getZ() + o.z;
        BlockParticleOption glass = new BlockParticleOption(ParticleTypes.BLOCK, paneGlass(k).defaultBlockState());
        sl.sendParticles(glass, x, getY() + 0.2, z, 6, 0.2, 0.1, 0.2, 0.12);
        sl.sendParticles(glitter(k), x, getY() + 0.3, z, 5, 0.35, 0.2, 0.35, 0.0);
        if (k % 2 == 0) {
            sl.playSound(null, x, getY() + 0.5, z, SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.PLAYERS, 1.0F, 1.2F + (k % 5) * 0.1F);
        } else {
            sl.playSound(null, x, getY() + 0.5, z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 0.6F, 1.5F + (k % 3) * 0.1F);
        }
        for (LivingEntity v : targets(sl, owner, x, z, SHARD_HIT_RADIUS)) {
            v.invulnerableTime = 0;
            hit(v, owner, damage * 0.08F);
        }
    }

    private void hit(LivingEntity v, @Nullable LivingEntity owner, float amount) {
        if (owner != null) {
            DamageSources.applyDamage(v, amount, ModSpells.PRISM_CRUSH.get().getDamageSource(this, owner));
        } else {
            v.hurt(damageSources().magic(), amount);
        }
    }

    /** Mobs only: never the caster, its allies, its pets or any player. */
    private List<LivingEntity> targets(ServerLevel sl, @Nullable LivingEntity owner, double x, double z, float r) {
        AABB box = new AABB(x - r, getY() - 1.5, z - r, x + r, getY() + 4.0, z + r);
        return sl.getEntitiesOfClass(LivingEntity.class, box, e -> {
            if (!e.isAlive() || e == owner || e instanceof Player || !(e instanceof Mob)) return false;
            if (owner != null) {
                if (e.isAlliedTo(owner) || owner.isAlliedTo(e)) return false;
                if (e instanceof OwnableEntity own && owner.getUUID().equals(own.getOwnerUUID())) return false;
            }
            double dx = e.getX() - x, dz = e.getZ() - z;
            return dx * dx + dz * dz <= r * r;
        });
    }

    private static Block paneGlass(int i) {
        return switch (Math.floorMod(i, 6)) {
            case 0 -> Blocks.RED_STAINED_GLASS;
            case 1 -> Blocks.ORANGE_STAINED_GLASS;
            case 2 -> Blocks.YELLOW_STAINED_GLASS;
            case 3 -> Blocks.LIME_STAINED_GLASS;
            case 4 -> Blocks.LIGHT_BLUE_STAINED_GLASS;
            default -> Blocks.PURPLE_STAINED_GLASS;
        };
    }

    private static DustParticleOptions glitter(int i) {
        int c = rainbow(i);
        return new DustParticleOptions(new Vector3f(((c >> 16) & 0xFF) / 255.0F, ((c >> 8) & 0xFF) / 255.0F, (c & 0xFF) / 255.0F), 0.9F);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.contains("Age")) tickCount = tag.getInt("Age");
        if (tag.contains("Damage")) damage = tag.getFloat("Damage");
        if (tag.hasUUID("Owner")) ownerUuid = tag.getUUID("Owner");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Age", tickCount);
        tag.putFloat("Damage", damage);
        if (ownerUuid != null) tag.putUUID("Owner", ownerUuid);
    }

    /** The crush's age rides in the spawn packet, so a client that starts seeing it late joins the same moment. */
    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket(ServerEntity serverEntity) {
        return new ClientboundAddEntityPacket(this, serverEntity, tickCount);
    }

    @Override
    public void recreateFromPacket(ClientboundAddEntityPacket packet) {
        super.recreateFromPacket(packet);
        tickCount = Math.max(0, packet.getData());
    }
}
