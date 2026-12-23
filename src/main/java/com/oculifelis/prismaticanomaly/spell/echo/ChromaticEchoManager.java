package com.oculifelis.prismaticanomaly.spell.echo;

import com.fundamentum.thrown.ThrownWeapon;
import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.entity.spell.ChromaticEchoEntity;
import io.redspace.ironsspellbooks.api.events.SpellOnCastEvent;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.entity.mobs.IMagicSummon;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.projectile.ThrownEgg;
import net.minecraft.world.entity.projectile.ThrownEnderpearl;
import net.minecraft.world.entity.projectile.ThrownExperienceBottle;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BoatItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.EggItem;
import net.minecraft.world.item.EmptyMapItem;
import net.minecraft.world.item.EnderEyeItem;
import net.minecraft.world.item.EnderpearlItem;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.ExperienceBottleItem;
import net.minecraft.world.item.FireworkRocketItem;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.KnowledgeBookItem;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.WritableBookItem;
import net.minecraft.world.item.WrittenBookItem;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Server side of Chromatic Echo. Each active cast keeps two echoes, each backed by an
 * {@link EchoFakePlayer} that repeats the caster's melee hits, item uses, bow releases and
 * spell casts from the echo's own spot. Projectiles the caster makes that no puppet copy
 * covered are duplicated from each echo instead.
 */
@EventBusSubscriber(modid = PrismaticAnomalyMod.MOD_ID)
public final class ChromaticEchoManager {
    public static final String COPY_TAG = "prismatic_echo_copy";
    private static final int COPY_ARROW_LIFETIME = 100;
    private static final double AIM_RANGE = 64.0D;

    private static final Map<UUID, Session> SESSIONS = new HashMap<>();
    private static final Map<UUID, Session> BY_FAKE = new HashMap<>();
    private static final List<PendingEcho> PENDING = new ArrayList<>();
    private static final Set<String> WARNED = new HashSet<>();
    private static boolean busy;

    private ChromaticEchoManager() {}

    private static final class Session {
        final UUID ownerId;
        final ServerLevel level;
        final ChromaticEchoEntity[] clones = new ChromaticEchoEntity[2];
        final EchoFakePlayer[] fakes = new EchoFakePlayer[2];
        final long endTick;
        final float damageShare;
        long coveredTick = Long.MIN_VALUE;
        final Map<Entity, Long> copies = new HashMap<>();

        Session(ServerPlayer owner, long endTick, float damageShare) {
            this.ownerId = owner.getUUID();
            this.level = owner.serverLevel();
            this.endTick = endTick;
            this.damageShare = damageShare;
        }
    }

    private record PendingEcho(Session session, EntityType<?> type, CompoundTag tag, Vec3 offsetFromEye, Vec3 velocity, Vec3 aim) {}

    /** A copy that did not apply, without anything worth logging. */
    private static final class SkipCopy extends RuntimeException {
        static final SkipCopy INSTANCE = new SkipCopy();

        private SkipCopy() {
            super(null, null, false, false);
        }
    }

    @FunctionalInterface
    private interface PuppetAction {
        void run(EchoFakePlayer fake) throws Exception;
    }

    // ---------------------------------------------------------------- lifecycle

    public static void start(ServerPlayer owner, int durationTicks, float damageShare) {
        end(owner.getUUID());
        ServerLevel level = owner.serverLevel();
        Session session = new Session(owner, level.getGameTime() + durationTicks, damageShare);
        for (int i = 0; i < 2; i++) {
            int side = i == 0 ? -1 : 1;
            ChromaticEchoEntity clone = new ChromaticEchoEntity(level, owner, side, durationTicks);
            level.addFreshEntity(clone);
            session.clones[i] = clone;
            EchoFakePlayer fake = new EchoFakePlayer(level, owner, side, damageShare);
            session.fakes[i] = fake;
            BY_FAKE.put(fake.getUUID(), session);
        }
        SESSIONS.put(owner.getUUID(), session);
    }

    public static void end(UUID ownerId) {
        Session session = SESSIONS.remove(ownerId);
        if (session == null) {
            return;
        }
        for (ChromaticEchoEntity clone : session.clones) {
            if (clone != null && !clone.isRemoved()) {
                clone.discard();
            }
        }
        for (EchoFakePlayer fake : session.fakes) {
            if (fake != null) {
                BY_FAKE.remove(fake.getUUID());
            }
        }
        for (Entity copy : session.copies.keySet()) {
            if ((copy instanceof AbstractArrow || copy instanceof ThrownWeapon) && !copy.isRemoved()) {
                copy.discard();
            }
        }
        session.copies.clear();
        PENDING.removeIf(p -> p.session() == session);
    }

    public static boolean isActive(Player player) {
        return active(player) != null;
    }

    @Nullable
    private static Session active(Player player) {
        if (!(player instanceof ServerPlayer sp) || player instanceof FakePlayer) {
            return null;
        }
        Session session = SESSIONS.get(sp.getUUID());
        if (session == null || session.level != sp.level() || !sp.isAlive()) {
            return null;
        }
        if (sp.serverLevel().getGameTime() >= session.endTick) {
            return null;
        }
        return session;
    }

    @Nullable
    private static ServerPlayer ownerOf(Session session) {
        return session.level.getServer().getPlayerList().getPlayer(session.ownerId);
    }

    // ---------------------------------------------------------------- shared helpers

    private static Vec3 feet(Session session, ServerPlayer owner, int index) {
        ChromaticEchoEntity clone = session.clones[index];
        if (clone != null && !clone.isRemoved()) {
            return ChromaticEchoEntity.anchor(owner, clone.getSide(), owner.yBodyRot);
        }
        return ChromaticEchoEntity.anchor(owner, index == 0 ? -1 : 1, owner.yBodyRot);
    }

    private static boolean cloneAlive(Session session, int index) {
        ChromaticEchoEntity clone = session.clones[index];
        return clone != null && !clone.isRemoved();
    }

    /** The point the caster is looking at, up to 64 blocks out. */
    private static Vec3 aimPoint(ServerPlayer owner) {
        Vec3 eye = owner.getEyePosition();
        Vec3 look = owner.getLookAngle();
        Vec3 end = eye.add(look.scale(AIM_RANGE));
        BlockHitResult blockHit = owner.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner));
        Vec3 limit = blockHit.getType() == HitResult.Type.MISS ? end : blockHit.getLocation();
        AABB box = owner.getBoundingBox().expandTowards(look.scale(AIM_RANGE)).inflate(1.0D);
        EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(owner, eye, limit, box,
                e -> !e.isSpectator() && e.isPickable() && !(e instanceof ChromaticEchoEntity), eye.distanceToSqr(limit));
        if (entityHit != null) {
            return entityHit.getEntity().getBoundingBox().getCenter();
        }
        return limit;
    }

    private static String keyOf(ItemStack stack) {
        ResourceLocation key = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return key.toString();
    }

    private static void warnOnce(String key, Throwable t) {
        if (WARNED.add(key)) {
            PrismaticAnomalyMod.LOGGER.warn("Chromatic Echo could not copy {}; echo shots will cover it instead", key, t);
        }
    }

    /**
     * Runs {@code action} once per live echo with its stand-in placed and aimed. Marks this
     * tick as covered when at least one copy went through, so the caster's own projectiles
     * from the same action are not duplicated a second time.
     */
    private static boolean runPuppets(Session session, ServerPlayer owner, Vec3 aim, String key, PuppetAction action) {
        boolean any = false;
        busy = true;
        try {
            for (int i = 0; i < 2; i++) {
                if (!cloneAlive(session, i)) {
                    continue;
                }
                EchoFakePlayer fake = session.fakes[i];
                try {
                    fake.mirror(owner, feet(session, owner, i), aim);
                    action.run(fake);
                    any = true;
                } catch (SkipCopy skip) {
                    // nothing to copy for this one
                } catch (Throwable t) {
                    warnOnce(key, t);
                } finally {
                    try {
                        fake.stopUsingItem();
                    } catch (Throwable ignored) {
                    }
                }
            }
        } finally {
            busy = false;
        }
        if (any) {
            session.coveredTick = session.level.getGameTime();
        }
        return any;
    }

    private static boolean isSpellbookItem(ItemStack stack) {
        for (Class<?> c = stack.getItem().getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            if (c.getName().startsWith("io.redspace.ironsspellbooks")) {
                return true;
            }
            for (Class<?> iface : c.getInterfaces()) {
                if (iface.getName().startsWith("io.redspace.ironsspellbooks")) {
                    return true;
                }
            }
        }
        if ("irons_spellbooks".equals(BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace())) {
            return true;
        }
        for (DataComponentType<?> type : stack.getComponents().keySet()) {
            ResourceLocation key = BuiltInRegistries.DATA_COMPONENT_TYPE.getKey(type);
            if (key != null && "irons_spellbooks".equals(key.getNamespace())) {
                return true;
            }
        }
        return false;
    }

    private static boolean neverCopied(ItemStack stack) {
        Item item = stack.getItem();
        return stack.isEmpty()
                || item instanceof BlockItem
                || item instanceof BucketItem
                || item instanceof SpawnEggItem
                || item instanceof EnderEyeItem
                || item instanceof EnderpearlItem
                || item instanceof EggItem
                || item instanceof ExperienceBottleItem
                || item instanceof BoatItem
                || item instanceof FishingRodItem
                || item instanceof EmptyMapItem
                || item instanceof FireworkRocketItem
                || item instanceof KnowledgeBookItem
                || item instanceof WritableBookItem
                || item instanceof WrittenBookItem
                || Equipable.get(stack) != null
                || stack.has(DataComponents.FOOD)
                // Loot and event starters: a copy would roll real rewards or start the real event.
                || item instanceof com.fundamentum.bossbag.BossBagItem
                || item instanceof com.oculifelis.prismaticanomaly.item.RiftResonatorItem
                || stack.is(com.oculifelis.prismaticanomaly.registry.ModTags.Items.ECHO_NEVER_COPIED)
                || isSpellbookItem(stack);
    }

    // ---------------------------------------------------------------- puppet copies

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onAttack(AttackEntityEvent event) {
        if (busy) {
            return;
        }
        Session session = active(event.getEntity());
        if (session == null) {
            return;
        }
        ServerPlayer owner = (ServerPlayer) event.getEntity();
        Entity target = event.getTarget();
        if (target instanceof ChromaticEchoEntity || !target.isAttackable()) {
            return;
        }
        float strength = owner.getAttackStrengthScale(0.5F);
        Vec3 aim = target.getBoundingBox().getCenter();
        runPuppets(session, owner, aim, "attack with " + keyOf(owner.getMainHandItem()), fake -> {
            fake.setAttackStrengthTicks(Mth.ceil(strength * fake.getCurrentItemAttackStrengthDelay()));
            fake.attack(target);
        });
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (busy || event.getLevel().isClientSide) {
            return;
        }
        Session session = active(event.getEntity());
        if (session == null) {
            return;
        }
        ServerPlayer owner = (ServerPlayer) event.getEntity();
        InteractionHand hand = event.getHand();
        ItemStack stack = owner.getItemInHand(hand);
        if (neverCopied(stack)) {
            return;
        }
        boolean chargedCrossbow = stack.getItem() instanceof CrossbowItem && CrossbowItem.isCharged(stack);
        if (!chargedCrossbow && stack.getUseDuration(owner) > 0) {
            return; // copied when the caster lets go
        }
        if (owner.getCooldowns().isOnCooldown(stack.getItem())) {
            return;
        }
        Vec3 aim = aimPoint(owner);
        runPuppets(session, owner, aim, "use of " + keyOf(stack), fake -> {
            ItemStack held = fake.getItemInHand(hand);
            fake.getCooldowns().removeCooldown(held.getItem());
            if (!fake.gameMode.useItem(fake, fake.serverLevel(), held, hand).consumesAction()) {
                throw SkipCopy.INSTANCE;
            }
        });
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onReleaseItem(LivingEntityUseItemEvent.Stop event) {
        if (busy || !(event.getEntity() instanceof Player player) || player.level().isClientSide) {
            return;
        }
        Session session = active(player);
        if (session == null) {
            return;
        }
        ServerPlayer owner = (ServerPlayer) player;
        ItemStack stack = event.getItem();
        if (neverCopied(stack)) {
            return;
        }
        UseAnim anim = stack.getUseAnimation();
        if (anim == UseAnim.EAT || anim == UseAnim.DRINK || anim == UseAnim.BLOCK || anim == UseAnim.SPYGLASS
                || anim == UseAnim.TOOT_HORN || anim == UseAnim.BRUSH || anim == UseAnim.CROSSBOW) {
            return;
        }
        InteractionHand hand = owner.getUsedItemHand();
        int remaining = event.getDuration();
        Vec3 aim = aimPoint(owner);
        runPuppets(session, owner, aim, "release of " + keyOf(stack), fake -> {
            ItemStack held = fake.getItemInHand(hand);
            fake.getCooldowns().removeCooldown(held.getItem());
            fake.gameMode.useItem(fake, fake.serverLevel(), held, hand);
            if (!fake.isUsingItem()) {
                throw SkipCopy.INSTANCE;
            }
            fake.setUseItemRemainingTicks(remaining);
            fake.releaseUsingItem();
        });
    }

    @SubscribeEvent
    public static void onSpellCast(SpellOnCastEvent event) {
        if (busy || event.getEntity().level().isClientSide) {
            return;
        }
        Session session = active(event.getEntity());
        if (session == null) {
            return;
        }
        String spellId = event.getSpellId();
        AbstractSpell spell = SpellRegistry.getSpell(spellId);
        if (spell == null || spell == SpellRegistry.none() || spell.getCastType() == CastType.CONTINUOUS) {
            return;
        }
        ServerPlayer owner = (ServerPlayer) event.getEntity();
        int spellLevel = event.getSpellLevel();
        Vec3 aim = aimPoint(owner);
        runPuppets(session, owner, aim, "spell " + spellId, fake -> {
            ServerLevel level = fake.serverLevel();
            MagicData magic = MagicData.getPlayerMagicData(fake);
            magic.resetAdditionalCastData();
            if (!spell.checkPreCastConditions(level, spellLevel, fake, magic)) {
                throw SkipCopy.INSTANCE;
            }
            spell.onCast(level, spellLevel, fake, CastSource.NONE, magic);
            magic.resetAdditionalCastData();
        });
    }

    // ---------------------------------------------------------------- echo shots

    private static boolean neverEchoed(Entity entity) {
        return entity instanceof FishingHook
                || entity instanceof ThrownEnderpearl
                || entity instanceof ThrownExperienceBottle
                || entity instanceof ThrownEgg
                || (entity instanceof FireworkRocketEntity rocket && !rocket.isShotAtAngle());
    }

    @Nullable
    private static Session sessionOfFake(@Nullable Entity entity) {
        return entity instanceof EchoFakePlayer fake ? BY_FAKE.get(fake.getUUID()) : null;
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide || event.loadedFromDisk() || SESSIONS.isEmpty()) {
            return;
        }
        Entity entity = event.getEntity();
        if (entity instanceof Projectile projectile) {
            Entity owner = projectile.getOwner();
            if (owner instanceof EchoFakePlayer) {
                projectile.addTag(COPY_TAG);
                if (projectile instanceof AbstractArrow arrow) {
                    arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
                } else if (projectile instanceof ThrownWeapon thrown) {
                    thrown.pickup = false;
                }
                Session session = sessionOfFake(owner);
                if (session != null) {
                    session.copies.put(projectile, session.level.getGameTime());
                }
                return;
            }
            if (busy || projectile.getTags().contains(COPY_TAG) || !(owner instanceof ServerPlayer caster)) {
                return;
            }
            Session session = active(caster);
            if (session == null || session.level != event.getLevel()
                    || session.coveredTick == session.level.getGameTime() || neverEchoed(projectile)) {
                return;
            }
            CompoundTag tag = projectile.saveWithoutId(new CompoundTag());
            tag.remove("UUID");
            PENDING.add(new PendingEcho(session, projectile.getType(), tag,
                    projectile.position().subtract(caster.getEyePosition()), projectile.getDeltaMovement(), aimPoint(caster)));
            return;
        }
        if (entity instanceof Mob && ownedByFake(entity)) {
            event.setCanceled(true);
        }
    }

    private static boolean ownedByFake(Entity entity) {
        try {
            if (entity instanceof IMagicSummon summon && summon.getSummoner() instanceof EchoFakePlayer) {
                return true;
            }
            if (entity instanceof OwnableEntity ownable && ownable.getOwnerUUID() != null && BY_FAKE.containsKey(ownable.getOwnerUUID())) {
                return true;
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    private static void spawnEchoes(PendingEcho pending) {
        Session session = pending.session();
        ServerPlayer owner = ownerOf(session);
        if (owner == null || active(owner) != session) {
            return;
        }
        for (int i = 0; i < 2; i++) {
            if (!cloneAlive(session, i)) {
                continue;
            }
            String key = "echo shot " + EntityType.getKey(pending.type());
            try {
                Entity copy = pending.type().create(session.level);
                if (!(copy instanceof Projectile projectile)) {
                    continue;
                }
                projectile.load(pending.tag().copy());
                projectile.setOwner(session.fakes[i]);
                Vec3 eye = feet(session, owner, i).add(0.0D, owner.getEyeHeight(), 0.0D);
                Vec3 spawn = eye.add(pending.offsetFromEye());
                Vec3 velocity = pending.velocity();
                double speed = velocity.length();
                if (speed > 1.0E-3D) {
                    Vec3 dir = pending.aim().subtract(spawn);
                    if (dir.lengthSqr() < 0.25D) {
                        dir = velocity;
                    }
                    velocity = dir.normalize().scale(speed);
                }
                double horiz = velocity.horizontalDistance();
                float yaw = speed > 1.0E-3D ? (float) (Mth.atan2(velocity.x, velocity.z) * Mth.RAD_TO_DEG) : projectile.getYRot();
                float pitch = speed > 1.0E-3D ? (float) (Mth.atan2(velocity.y, horiz) * Mth.RAD_TO_DEG) : projectile.getXRot();
                projectile.moveTo(spawn.x, spawn.y, spawn.z, yaw, pitch);
                projectile.setDeltaMovement(velocity);
                if (projectile instanceof AbstractArrow arrow) {
                    arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
                }
                projectile.addTag(COPY_TAG);
                busy = true;
                try {
                    session.level.addFreshEntity(projectile);
                } finally {
                    busy = false;
                }
            } catch (Throwable t) {
                warnOnce(key, t);
            }
        }
    }

    // ---------------------------------------------------------------- ticking and ending

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (!PENDING.isEmpty()) {
            List<PendingEcho> batch = new ArrayList<>(PENDING);
            PENDING.clear();
            for (PendingEcho pending : batch) {
                spawnEchoes(pending);
            }
        }
        if (SESSIONS.isEmpty()) {
            return;
        }
        List<UUID> ended = new ArrayList<>();
        for (Session session : SESSIONS.values()) {
            ServerPlayer owner = ownerOf(session);
            long now = session.level.getGameTime();
            boolean clonesGone = !cloneAlive(session, 0) && !cloneAlive(session, 1);
            if (owner == null || !owner.isAlive() || owner.level() != session.level || now >= session.endTick || clonesGone) {
                ended.add(session.ownerId);
                continue;
            }
            Iterator<Map.Entry<Entity, Long>> it = session.copies.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<Entity, Long> entry = it.next();
                Entity copy = entry.getKey();
                if (copy.isRemoved()) {
                    it.remove();
                } else if ((copy instanceof AbstractArrow || copy instanceof ThrownWeapon) && now - entry.getValue() > COPY_ARROW_LIFETIME) {
                    copy.discard();
                    it.remove();
                }
            }
        }
        ended.forEach(ChromaticEchoManager::end);
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && !(player instanceof FakePlayer)) {
            end(player.getUUID());
        }
    }

    @SubscribeEvent
    public static void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        end(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        end(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        SESSIONS.clear();
        BY_FAKE.clear();
        PENDING.clear();
        busy = false;
    }

    // ---------------------------------------------------------------- damage and safety

    private record EchoHit(UUID ownerId, float damageShare) {}

    @Nullable
    private static EchoHit echoHit(@Nullable Entity attacker, @Nullable Entity direct) {
        if (attacker instanceof EchoFakePlayer fake) {
            return new EchoHit(fake.getOwnerUuid(), fake.getDamageShare());
        }
        if (attacker instanceof ChromaticEchoEntity clone) {
            UUID ownerId = clone.getOwnerUuid();
            Session session = SESSIONS.get(ownerId);
            return session == null ? null : new EchoHit(ownerId, session.damageShare);
        }
        if (direct instanceof Projectile projectile && direct.getTags().contains(COPY_TAG)
                && projectile.getOwner() instanceof EchoFakePlayer fake) {
            return new EchoHit(fake.getOwnerUuid(), fake.getDamageShare());
        }
        return null;
    }

    public static boolean isFriendlyToEcho(@Nullable Entity caster, Entity target) {
        if (!(caster instanceof EchoFakePlayer fake) || !(target instanceof LivingEntity living)) {
            return false;
        }
        UUID ownerId = fake.getOwnerUuid();
        return isOwnersSide(living, ownerId, target.level().getPlayerByUUID(ownerId));
    }

    private static boolean isOwnersSide(LivingEntity target, UUID ownerId, @Nullable Player owner) {
        if (target instanceof ChromaticEchoEntity || target instanceof EchoFakePlayer || target.getUUID().equals(ownerId)) {
            return true;
        }
        if (target instanceof OwnableEntity ownable && ownerId.equals(ownable.getOwnerUUID())) {
            return true;
        }
        try {
            if (target instanceof IMagicSummon summon && summon.getSummoner() != null && ownerId.equals(summon.getSummoner().getUUID())) {
                return true;
            }
        } catch (Throwable ignored) {
        }
        return owner != null && target.isAlliedTo(owner);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        EchoHit hit = echoHit(event.getSource().getEntity(), event.getSource().getDirectEntity());
        if (hit == null) return;
        UUID ownerId = hit.ownerId();
        LivingEntity target = event.getEntity();
        Player owner = target.level().getPlayerByUUID(ownerId);
        if (isOwnersSide(target, ownerId, owner)) {
            event.setCanceled(true);
            return;
        }
        event.setAmount(event.getAmount() * hit.damageShare());
        // An echo hit lands on top of the caster's own hit, so it skips the hurt cooldown and
        // leaves the cooldown the target already had.
        int before = target.invulnerableTime;
        target.invulnerableTime = 0;
        event.setInvulnerabilityTicks(before);
    }

    @SubscribeEvent
    public static void onDamaged(LivingDamageEvent.Post event) {
        LivingEntity target = event.getEntity();
        if (target.getLastHurtByMob() instanceof EchoFakePlayer fake) {
            Player owner = target.level().getPlayerByUUID(fake.getOwnerUuid());
            target.setLastHurtByMob(owner);
        }
    }

    @SubscribeEvent
    public static void onChangeTarget(LivingChangeTargetEvent event) {
        LivingEntity next = event.getNewAboutToBeSetTarget();
        if (next instanceof EchoFakePlayer fake) {
            Player owner = event.getEntity().level().getPlayerByUUID(fake.getOwnerUuid());
            event.setNewAboutToBeSetTarget(owner != null && owner.isAlive() ? owner : null);
        } else if (next instanceof ChromaticEchoEntity) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (event.getPlayer() instanceof EchoFakePlayer) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getEntity() instanceof EchoFakePlayer) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onUseBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getEntity() instanceof EchoFakePlayer) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onHitBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (event.getEntity() instanceof EchoFakePlayer) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onExplosion(ExplosionEvent.Detonate event) {
        if (BY_FAKE.isEmpty()) {
            return;
        }
        Entity indirect = event.getExplosion().getIndirectSourceEntity();
        Entity direct = event.getExplosion().getDirectSourceEntity();
        if (indirect instanceof EchoFakePlayer || (direct != null && direct.getTags().contains(COPY_TAG))) {
            event.getAffectedBlocks().clear();
        }
    }
}
