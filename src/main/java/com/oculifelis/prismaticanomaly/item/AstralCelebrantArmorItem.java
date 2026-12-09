package com.oculifelis.prismaticanomaly.item;

import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.client.renderer.AstralCelebrantArmorRenderer;
import com.oculifelis.prismaticanomaly.registry.ModArmorMaterials;
import com.oculifelis.prismaticanomaly.registry.ModAttributes;
import io.redspace.ironsspellbooks.api.registry.AttributeRegistry;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animatable.client.GeoRenderProvider;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.function.Consumer;

public class AstralCelebrantArmorItem extends ArmorItem implements GeoItem {
    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("animation.astral_celebrant.idle");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public AstralCelebrantArmorItem(Type type, Properties properties) {
        super(ModArmorMaterials.ASTRAL_CELEBRANT, type, properties);
    }

    @Override
    public ItemAttributeModifiers getDefaultAttributeModifiers(ItemStack stack) {
        ItemAttributeModifiers.Builder builder = ItemAttributeModifiers.builder();
        for (ItemAttributeModifiers.Entry entry : super.getDefaultAttributeModifiers(stack).modifiers()) {
            builder.add(entry.attribute(), entry.modifier(), entry.slot());
        }
        EquipmentSlotGroup slotGroup = EquipmentSlotGroup.bySlot(this.type.getSlot());
        String suffix = this.type.getName();

        builder.add(AttributeRegistry.MAX_MANA,
                new AttributeModifier(PrismaticAnomalyMod.id("astral_mana_" + suffix), 125.0D, AttributeModifier.Operation.ADD_VALUE),
                slotGroup);
        builder.add(ModAttributes.PRISMATIC_SPELL_POWER,
                new AttributeModifier(PrismaticAnomalyMod.id("astral_prismatic_" + suffix), 0.08D, AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
                slotGroup);
        builder.add(AttributeRegistry.MANA_REGEN,
                new AttributeModifier(PrismaticAnomalyMod.id("astral_regen_" + suffix), 0.05D, AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
                slotGroup);

        return builder.build();
    }

    @Override
    public void createGeoRenderer(Consumer<GeoRenderProvider> consumer) {
        consumer.accept(new GeoRenderProvider() {
            private AstralCelebrantArmorRenderer renderer;

            @Override
            public <T extends LivingEntity> HumanoidModel<?> getGeoArmorRenderer(@Nullable T livingEntity, ItemStack itemStack, @Nullable EquipmentSlot equipmentSlot, @Nullable HumanoidModel<T> original) {
                if (this.renderer == null) {
                    this.renderer = new AstralCelebrantArmorRenderer();
                }
                return this.renderer;
            }
        });
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "idle_controller", 0, state -> state.setAndContinue(IDLE_ANIM)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
