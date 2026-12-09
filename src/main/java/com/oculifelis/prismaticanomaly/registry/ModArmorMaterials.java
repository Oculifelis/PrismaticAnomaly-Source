package com.oculifelis.prismaticanomaly.registry;

import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import net.minecraft.Util;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.EnumMap;
import java.util.List;

public final class ModArmorMaterials {
    public static final DeferredRegister<ArmorMaterial> ARMOR_MATERIALS =
            DeferredRegister.create(Registries.ARMOR_MATERIAL, PrismaticAnomalyMod.MOD_ID);

    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> PRISMWEAVER =
            ARMOR_MATERIALS.register("prismweaver", () -> new ArmorMaterial(
                    Util.make(new EnumMap<>(ArmorItem.Type.class), map -> {
                        map.put(ArmorItem.Type.BOOTS, 2);
                        map.put(ArmorItem.Type.LEGGINGS, 5);
                        map.put(ArmorItem.Type.CHESTPLATE, 6);
                        map.put(ArmorItem.Type.HELMET, 2);
                    }),
                    20,
                    SoundEvents.ARMOR_EQUIP_LEATHER,
                    () -> Ingredient.of(ModItems.PRISMATIC_RUNE.get()),
                    List.of(new ArmorMaterial.Layer(PrismaticAnomalyMod.id("prismweaver"))),
                    0.5F,
                    0.0F
            ));

    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> ASTRAL_CELEBRANT =
            ARMOR_MATERIALS.register("astral_celebrant", () -> new ArmorMaterial(
                    Util.make(new EnumMap<>(ArmorItem.Type.class), map -> {
                        map.put(ArmorItem.Type.BOOTS, 3);
                        map.put(ArmorItem.Type.LEGGINGS, 6);
                        map.put(ArmorItem.Type.CHESTPLATE, 8);
                        map.put(ArmorItem.Type.HELMET, 3);
                        map.put(ArmorItem.Type.BODY, 8);
                    }),
                    22,
                    SoundEvents.ARMOR_EQUIP_NETHERITE,
                    () -> Ingredient.of(ModItems.PRISMATIC_ICHOR.get()),
                    List.of(new ArmorMaterial.Layer(PrismaticAnomalyMod.id("astral_celebrant"))),
                    2.5F,
                    0.05F
            ));

    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> CHOIR_REGALIA =
            ARMOR_MATERIALS.register("choir_regalia", () -> new ArmorMaterial(
                    Util.make(new EnumMap<>(ArmorItem.Type.class), map -> {
                        map.put(ArmorItem.Type.BOOTS, 4);
                        map.put(ArmorItem.Type.LEGGINGS, 7);
                        map.put(ArmorItem.Type.CHESTPLATE, 9);
                        map.put(ArmorItem.Type.HELMET, 4);
                        map.put(ArmorItem.Type.BODY, 9);
                    }),
                    24,
                    SoundEvents.ARMOR_EQUIP_NETHERITE,
                    () -> Ingredient.of(ModItems.FOLDED_CORE.get()),
                    List.of(new ArmorMaterial.Layer(PrismaticAnomalyMod.id("choir_regalia"))),
                    3.5F,
                    0.1F
            ));

    public static void register(IEventBus bus) {
        ARMOR_MATERIALS.register(bus);
    }

    private ModArmorMaterials() {}
}
