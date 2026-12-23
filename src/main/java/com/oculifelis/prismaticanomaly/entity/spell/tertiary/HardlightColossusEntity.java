package com.oculifelis.prismaticanomaly.entity.spell.tertiary;

import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.registry.ModEntities;
import com.oculifelis.prismaticanomaly.registry.ModParticles;
import com.oculifelis.prismaticanomaly.registry.ModSounds;
import com.oculifelis.prismaticanomaly.registry.ModSpells;
import com.oculifelis.prismaticanomaly.spell.PrismaticSynergyHandler;
import com.oculifelis.prismaticanomaly.spell.tertiary.TertiaryTuning;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.List;

/**
 * Hardlight Colossus: two giant hardlight arms on the caster's shoulders and a plate across the back. Every swing of
 * the caster's hand throws a punch from the next arm; blows from behind are caught by the plate until it breaks.
 */
@EventBusSubscriber(modid = PrismaticAnomalyMod.MOD_ID)
public class HardlightColossusEntity extends TertiarySpellEntity {
    private static final EntityDataAccessor<Integer> PUNCH_TICK = SynchedEntityData.defineId(HardlightColossusEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> PUNCH_ARM = SynchedEntityData.defineId(HardlightColossusEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> BLOCK_TICK = SynchedEntityData.defineId(HardlightColossusEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> PLATE = SynchedEntityData.defineId(HardlightColossusEntity.class, EntityDataSerializers.INT);

    public static final String SPELL = "hardlight_colossus";
    public static final int FORM = 12;
    public static final int FADE = 12;
    /** Ticks from a punch starting to its fist arriving. */
    public static final int REACH_TICKS = 3;
    public static final int PUNCH_TICKS = 9;

    private boolean lastSwinging;
    private int lastSwingTime;
    private int pendingPunch = -1;

    public HardlightColossusEntity(EntityType<? extends HardlightColossusEntity> type, Level level) {
        super(type, level);
    }

    public static void summon(ServerLevel level, LivingEntity caster, float damage) {
        for (HardlightColossusEntity old : level.getEntitiesOfClass(HardlightColossusEntity.class, caster.getBoundingBox().inflate(8),
                e -> e.ownerId() == caster.getId())) {
            old.discard();
        }
        HardlightColossusEntity e = new HardlightColossusEntity(ModEntities.HARDLIGHT_COLOSSUS.get(), level);
        e.setPos(caster.position());
        e.begin(caster, TertiaryTuning.i(SPELL, "duration_ticks", 400), damage);
        e.entityData.set(PLATE, TertiaryTuning.i(SPELL, "rear_blocks", 6));
        level.addFreshEntity(e);
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(), ModSounds.HARDLIGHT_COLOSSUS_FORM.get(), SoundSource.PLAYERS, 1.6F, 1.0F);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(PUNCH_TICK, -100).define(PUNCH_ARM, 0).define(BLOCK_TICK, -100).define(PLATE, 0);
    }

    public int punchTick() { return entityData.get(PUNCH_TICK); }
    public int punchArm() { return entityData.get(PUNCH_ARM); }
    public int blockTick() { return entityData.get(BLOCK_TICK); }
    public int plate() { return entityData.get(PLATE); }

    @Override
    protected void serverTick(ServerLevel level, LivingEntity owner, int age) {
        setPos(owner.position());
        boolean swinging = owner.swinging;
        // a swing begun before the last one ended keeps the flag up and only sends the swing clock back
        boolean began = swinging && (!lastSwinging || owner.swingTime < lastSwingTime);
        if (began && age >= FORM && age < duration() - FADE && age - punchTick() >= 5) {
            int arm = 1 - punchArm();
            entityData.set(PUNCH_ARM, arm);
            entityData.set(PUNCH_TICK, age);
            pendingPunch = age + REACH_TICKS;
            level.playSound(null, owner.getX(), owner.getY(), owner.getZ(), ModSounds.HARDLIGHT_COLOSSUS_SWING.get(), SoundSource.PLAYERS, 1.2F,
                    0.9F + random.nextFloat() * 0.2F);
        }
        lastSwinging = swinging;
        lastSwingTime = owner.swingTime;
        if (age == pendingPunch) {
            pendingPunch = -1;
            land(level, owner);
        }
    }

    private void land(ServerLevel level, LivingEntity owner) {
        double reach = TertiaryTuning.number(SPELL, "punch_reach", 6.5);
        Vec3 look = owner.getLookAngle();
        Vec3 eye = owner.getEyePosition();
        Vec3 fist = eye.add(look.scale(reach * 0.7));
        AABB box = new AABB(eye, eye.add(look.scale(reach))).inflate(1.8);
        boolean any = false;
        double knock = TertiaryTuning.number(SPELL, "knockback", 1.6);
        for (LivingEntity target : enemies(box, owner)) {
            Vec3 to = target.getBoundingBox().getCenter().subtract(eye);
            double along = to.dot(look);
            if (along < 0 || along > reach + target.getBbWidth()) continue;
            double off = to.subtract(look.scale(along)).length();
            if (off > 1.6 + target.getBbWidth() * 0.5 + along * 0.12) continue;
            if (strike(target, power, ModSpells.HARDLIGHT_COLOSSUS.get(), owner, true)) {
                any = true;
                PrismaticSynergyHandler.applyRefraction(target, 80, 1);
                Vec3 push = new Vec3(look.x, 0, look.z).normalize().scale(knock);
                launch(target, target.getDeltaMovement().add(push.x, 0.35 + Math.max(0, look.y) * 0.6, push.z));
            }
        }
        level.sendParticles(ModParticles.STAR_SPARK.get(), fist.x, fist.y, fist.z, any ? 18 : 6, 0.5, 0.5, 0.5, 0.25);
        if (any) {
            level.playSound(null, fist.x, fist.y, fist.z, ModSounds.HARDLIGHT_COLOSSUS_IMPACT.get(), SoundSource.PLAYERS, 1.5F,
                    0.85F + random.nextFloat() * 0.2F);
        }
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (!(victim.level() instanceof ServerLevel level)) return;
        Vec3 from = event.getSource().getSourcePosition();
        if (from == null) return;
        List<HardlightColossusEntity> mine = level.getEntitiesOfClass(HardlightColossusEntity.class, victim.getBoundingBox().inflate(4),
                e -> e.ownerId() == victim.getId() && e.plate() > 0);
        if (mine.isEmpty()) return;
        HardlightColossusEntity colossus = mine.get(0);
        int age = colossus.age();
        if (age < FORM || age >= colossus.duration() - FADE) return;
        Vec3 facing = Vec3.directionFromRotation(0, victim.getYRot());
        Vec3 to = new Vec3(from.x - victim.getX(), 0, from.z - victim.getZ());
        if (to.lengthSqr() < 1.0E-4 || to.normalize().dot(facing) > -TertiaryTuning.number(SPELL, "rear_cone", 0.2)) return;
        event.setCanceled(true);
        int left = colossus.plate() - 1;
        colossus.entityData.set(PLATE, left);
        colossus.entityData.set(BLOCK_TICK, age);
        Vec3 at = victim.position().add(facing.scale(-0.9)).add(0, 1.3, 0);
        level.sendParticles(ModParticles.RAINBOW_SPARK.get(), at.x, at.y, at.z, left == 0 ? 30 : 10, 0.6, 0.6, 0.6, 0.2);
        level.playSound(null, at.x, at.y, at.z, left == 0 ? ModSounds.HARDLIGHT_COLOSSUS_BREAK.get() : ModSounds.HARDLIGHT_COLOSSUS_BLOCK.get(),
                SoundSource.PLAYERS, 1.4F, 0.95F + level.random.nextFloat() * 0.1F);
        Entity attacker = event.getSource().getDirectEntity();
        if (attacker instanceof LivingEntity living && living.distanceToSqr(victim) < 16) {
            Vec3 push = new Vec3(living.getX() - victim.getX(), 0, living.getZ() - victim.getZ()).normalize().scale(0.8);
            launch(living, living.getDeltaMovement().add(push.x, 0.25, push.z));
        }
    }
}
