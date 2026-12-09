package com.oculifelis.prismaticanomaly.item;

import com.fundamentum.spear.Spears;
import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.registry.ModItems;
import com.oculifelis.prismaticanomaly.registry.ModParticles;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

public final class RefractedSpearItem extends SwordItem {
    private static final double JAB_REACH_BONUS = 1.5;
    private static final double ATTACK_DAMAGE_BONUS = 6.0;
    private static final int WINDUP = 10;
    private static final int CONTACT_COOLDOWN = 10;
    private static final int CHARGE_DURATION = 200;
    private static final int MAX_USE = 72_000;
    private final Map<LivingEntity, Map<Integer, Integer>> contacts = new WeakHashMap<>();

    public RefractedSpearItem(Properties properties) {
        super(Tiers.DIAMOND, properties.attributes(ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_ID, ATTACK_DAMAGE_BONUS,
                        AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_ID, 1.0 / 1.05 - 4,
                        AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .add(Spears.SPEAR_REACH, new AttributeModifier(PrismaticAnomalyMod.id("spear_reach"), JAB_REACH_BONUS,
                        AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .add(Spears.SPEAR_CHARGE_DAMAGE, new AttributeModifier(PrismaticAnomalyMod.id("spear_charge"), 0.12,
                        AttributeModifier.Operation.ADD_MULTIPLIED_BASE), EquipmentSlotGroup.MAINHAND)
                .build()));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        if (!user.isShiftKeyDown() && hand != InteractionHand.MAIN_HAND) return InteractionResultHolder.pass(stack);
        user.startUsingItem(hand);
        if (!level.isClientSide) {
            contacts.put(user, new HashMap<>());
            level.playSound(null, user.blockPosition(), SoundEvents.TRIDENT_RIPTIDE_1.value(), SoundSource.PLAYERS, 0.65F, 1.55F);
        }
        return InteractionResultHolder.consume(stack);
    }

    @Override public int getUseDuration(ItemStack stack, LivingEntity user) { return MAX_USE; }
    @Override public UseAnim getUseAnimation(ItemStack stack) { return UseAnim.SPEAR; }
    @Override public boolean isValidRepairItem(ItemStack stack, ItemStack repair) { return repair.is(ModItems.PRISMATIC_ICHOR.get()); }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int remaining) {
        if (!(level instanceof ServerLevel server) || !(user instanceof Player player) || user.isShiftKeyDown()) return;
        int time = MAX_USE - remaining - WINDUP;
        if (time < 0 || time > CHARGE_DURATION) return;
        Vec3 forward = user.getLookAngle();
        double speed = motion(user).dot(forward);
        Vec3 start = user.getEyePosition();
        double reach = player.getAttributeValue(Attributes.ENTITY_INTERACTION_RANGE);
        Vec3 end = level.clip(new ClipContext(start, start.add(forward.scale(reach)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, user)).getLocation();
        if (speed >= 4.6 && time % 3 == 0) particles(server, start.add(forward.scale(1.15)).add(0, -0.23, 0), 6);
        var recent = contacts.computeIfAbsent(user, ignored -> new HashMap<>());
        recent.entrySet().removeIf(entry -> time - entry.getValue() >= CONTACT_COOLDOWN);

        while (!stack.isEmpty()) {
            var hit = ProjectileUtil.getEntityHitResult(level, user, start, end,
                    user.getBoundingBox().expandTowards(end.subtract(start)).inflate(0.5),
                    entity -> entity.isPickable() && entity.isAlive() && !entity.isSpectator()
                            && !entity.isAlliedTo(user) && !entity.isPassengerOfSameVehicle(user)
                            && !recent.containsKey(entity.getId())
                            && (!(entity instanceof Player other) || player.canHarmPlayer(other)), 0.125F);
            if (hit == null) break;
            Entity hitEntity = hit.getEntity();
            recent.put(hitEntity.getId(), time);
            double relative = Math.max(0, speed - motion(hitEntity).dot(forward));
            boolean dismount = time <= 60 && speed >= 10.0;
            boolean knockback = time <= 130 && speed >= 5.1;
            boolean hurt = relative >= 4.6;
            if (!hurt && !dismount && !knockback) continue;
            DamageSource source = level.damageSources().playerAttack(player);
            float damage = (float) (user.getAttributeValue(Attributes.ATTACK_DAMAGE) + Math.floor(relative * 1.075));
            if (hurt && hitEntity.hurt(source, EnchantmentHelper.modifyDamage(server, stack, hitEntity, source, damage))) {
                EnchantmentHelper.doPostAttackEffectsWithItemSource(server, hitEntity, source, stack);
                stack.hurtAndBreak(1, user, user.getUsedItemHand() == InteractionHand.MAIN_HAND
                        ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
                particles(server, hit.getLocation(), 18);
                server.playSound(null, user.blockPosition(), SoundEvents.TRIDENT_HIT, SoundSource.PLAYERS, 1.0F, 1.35F);
            }
            if (hitEntity instanceof LivingEntity living && knockback) living.knockback(0.65, -forward.x, -forward.z);
            if (dismount && hitEntity.isPassenger()) hitEntity.stopRiding();
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, java.util.List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.prismatic_anomaly.refracted_spear").withStyle(ChatFormatting.AQUA));
    }

    private static Vec3 motion(Entity entity) {
        return (entity.isPassenger() ? entity.getRootVehicle() : entity).getKnownMovement().scale(20);
    }

    private static void particles(ServerLevel level, Vec3 point, int count) {
        level.sendParticles(ModParticles.STAR_SPARK.get(), point.x, point.y, point.z, count, 0.14, 0.13, 0.14, 0.12);
    }
}
