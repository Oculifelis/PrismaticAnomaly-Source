package com.oculifelis.prismaticanomaly.item;

import com.oculifelis.prismaticanomaly.registry.ModItems;
import com.oculifelis.prismaticanomaly.registry.ModDamageTypes;
import net.minecraft.world.entity.HumanoidArm;
import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.entity.spell.RefractionArcEntity;
import com.oculifelis.prismaticanomaly.registry.ModAttributes;
import com.oculifelis.prismaticanomaly.registry.ModParticles;
import com.oculifelis.prismaticanomaly.spell.PrismaticSynergyHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class SpectrumLongbowItem extends BowItem {
    public SpectrumLongbowItem(Properties properties) {
        super(properties);
    }

    @Override
    public ItemAttributeModifiers getDefaultAttributeModifiers(ItemStack stack) {
        ItemAttributeModifiers.Builder builder = ItemAttributeModifiers.builder();
        for (ItemAttributeModifiers.Entry entry : super.getDefaultAttributeModifiers(stack).modifiers()) {
            builder.add(entry.attribute(), entry.modifier(), entry.slot());
        }
        builder.add(ModAttributes.PRISMATIC_SPELL_POWER,
                new AttributeModifier(PrismaticAnomalyMod.id("spectrum_longbow_power"), 0.10D, AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
                EquipmentSlotGroup.MAINHAND);
        return builder.build();
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack repair) {
        return repair.is(ModItems.PRISMATIC_RUNE.get());
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
        int charge = this.getUseDuration(stack, entity) - timeLeft;
        float power = getPowerForTime(charge);
        if (power < 0.25F) return;

        if (level instanceof ServerLevel sl) {
            double range = 36.0 * power;
            Vec3 eye = entity.getEyePosition();
            Vec3 look = entity.getLookAngle().normalize();
            HitResult blockHit = sl.clip(new ClipContext(eye, eye.add(look.scale(range)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, entity));
            Vec3 endPos = blockHit.getLocation();

            // Hitscan light-arrow raycast!
            AABB search = new AABB(eye, endPos).inflate(1.25);
            LivingEntity bestTarget = null;
            double bestDist = eye.distanceToSqr(endPos);
            for (LivingEntity candidate : sl.getEntitiesOfClass(LivingEntity.class, search, e -> e != entity && e.isAlive() && !e.isAlliedTo(entity)
                    && !com.oculifelis.prismaticanomaly.spell.CasterRules.spares(entity, e))) {
                var hitOpt = candidate.getBoundingBox().inflate(0.45).clip(eye, endPos);
                if (hitOpt.isPresent()) {
                    double d = eye.distanceToSqr(hitOpt.get());
                    if (d < bestDist) {
                        bestDist = d;
                        bestTarget = candidate;
                        endPos = hitOpt.get();
                    }
                }
            }

            // Fire blazing hitscan light-beam arc!
            Vec3 bow = bowPosition(entity, eye, look);
            sl.addFreshEntity(new RefractionArcEntity(sl, bow.x, bow.y, bow.z, endPos.x, endPos.y, endPos.z).spectrum());
            sl.playSound(null, entity.blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 0.6F, 1.4F + power * 0.4F);
            sl.sendParticles(ModParticles.STAR_SPARK.get(), endPos.x, endPos.y, endPos.z, 16, 0.35, 0.35, 0.35, 0.12);

            if (bestTarget != null) {
                float dmg = 6.0F + 8.5F * power;
                bestTarget.hurt(ModDamageTypes.refraction(sl, entity), dmg);
                PrismaticSynergyHandler.applyRefraction(bestTarget, 160, power >= 0.95F ? 2 : 1);
            }
            if (entity instanceof Player p && !p.getAbilities().instabuild) {
                stack.hurtAndBreak(1, entity, LivingEntity.getSlotForHand(entity.getUsedItemHand()));
            }
        }
    }

    /** Where the bow sits in front of the drawing hand, so the shot leaves the bow and not the head. */
    private static Vec3 bowPosition(LivingEntity entity, Vec3 eye, Vec3 look) {
        HumanoidArm arm = entity.getUsedItemHand() == InteractionHand.MAIN_HAND ? entity.getMainArm() : entity.getMainArm().getOpposite();
        Vec3 right = look.cross(new Vec3(0, 1, 0));
        right = right.lengthSqr() < 1.0E-4 ? Vec3.ZERO : right.normalize();
        double side = arm == HumanoidArm.RIGHT ? 0.32 : -0.32;
        return eye.add(look.scale(0.75)).add(right.scale(side)).add(0, -0.28, 0);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        tooltip.add(Component.translatable("tooltip.prismatic_anomaly.spectrum_longbow").withStyle(ChatFormatting.AQUA));
    }
}
