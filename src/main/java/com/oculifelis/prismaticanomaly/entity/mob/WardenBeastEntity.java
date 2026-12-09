package com.oculifelis.prismaticanomaly.entity.mob;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * The warden beasts that guard the refracted spires: Prism Stag, Lantern Ape and Crest Raptor. Each walks and fights
 * with a plain melee hit plus two moves of its own. A move runs as an action: the beast plays the clip, holds still or
 * follows the move's own motion, and the move's effect lands on a set tick of the clip.
 */
public abstract class WardenBeastEntity extends Monster implements GeoEntity {
    protected static final int NONE = 0;
    protected static final int SPECIAL = 1;
    protected static final int CAST = 2;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final RawAnimation idleAnim;
    private final RawAnimation walkAnim;
    private final RawAnimation attackAnim;
    private final RawAnimation specialAnim;
    private final RawAnimation castAnim;

    private int action = NONE;
    private int actionTicks = 0;
    private int actionLength = 0;
    /** quiet ticks after any move, so two moves never run back to back */
    private int restTicks = 40;

    protected WardenBeastEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        String id = beastId();
        this.idleAnim = RawAnimation.begin().thenLoop("animation." + id + ".idle");
        this.walkAnim = RawAnimation.begin().thenLoop("animation." + id + ".walk");
        this.attackAnim = RawAnimation.begin().thenPlay("animation." + id + ".attack");
        this.specialAnim = RawAnimation.begin().thenPlay("animation." + id + ".special");
        this.castAnim = RawAnimation.begin().thenPlay("animation." + id + ".cast");
    }

    /** the registry path, which is also the name of its model, skin and clips */
    public abstract String beastId();

    /** pick a move for this tick, or do nothing; only called when no move is running and the rest is over */
    protected abstract void chooseMove(ServerLevel level, LivingEntity target, double distSqr);

    /** one tick of a running move; {@code elapsed} counts from 0 */
    protected abstract void moveTick(ServerLevel level, int action, int elapsed, LivingEntity target);

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, meleeSpeed(), false) {
            @Override
            public boolean canUse() {
                return !isActing() && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return !isActing() && super.canContinueToUse();
            }
        });
        this.goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 0.8D));
        this.goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 14.0F));
        this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    protected double meleeSpeed() {
        return 1.15D;
    }

    public boolean isActing() {
        return action != NONE;
    }

    /** start a move: plays "special" or "cast" for {@code length} ticks */
    protected void startMove(int which, int length) {
        action = which;
        actionTicks = 0;
        actionLength = length;
        getNavigation().stop();
        triggerAnim("action", which == SPECIAL ? "special" : "cast");
    }

    protected void endMove() {
        action = NONE;
        restTicks = 30 + random.nextInt(20);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel sl)) return;
        LivingEntity target = getTarget();
        if (action != NONE) {
            moveTick(sl, action, actionTicks, target);
            if (action != NONE && ++actionTicks >= actionLength) endMove();
            return;
        }
        if (restTicks > 0) {
            restTicks--;
            return;
        }
        if (target == null || !target.isAlive()) return;
        chooseMove(sl, target, distanceToSqr(target));
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        if (isActing()) return false;
        triggerAnim("action", "attack");
        return super.doHurtTarget(target);
    }

    /** a flat direction toward the target, or the way it faces */
    protected Vec3 flatToward(LivingEntity target) {
        Vec3 d = target == null ? Vec3.ZERO : target.position().subtract(position()).multiply(1, 0, 1);
        if (d.lengthSqr() < 1.0E-4) {
            float yaw = getYRot() * ((float) Math.PI / 180F);
            return new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
        }
        return d.normalize();
    }

    protected void faceToward(Vec3 dir) {
        float yaw = (float) (Math.atan2(dir.z, dir.x) * (180F / Math.PI)) - 90.0F;
        setYRot(yaw);
        yBodyRot = yaw;
        yHeadRot = yaw;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "move", 5,
                state -> state.setAndContinue(state.isMoving() ? walkAnim : idleAnim)));
        controllers.add(new AnimationController<>(this, "action", 2, state -> PlayState.STOP)
                .triggerableAnim("attack", attackAnim)
                .triggerableAnim("special", specialAnim)
                .triggerableAnim("cast", castAnim));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }
}
