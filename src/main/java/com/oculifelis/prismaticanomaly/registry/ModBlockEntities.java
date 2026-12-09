package com.oculifelis.prismaticanomaly.registry;

import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.block.entity.AuroraBrazierBlockEntity;
import com.oculifelis.prismaticanomaly.block.entity.RefractionPylonBlockEntity;
import com.oculifelis.prismaticanomaly.block.entity.StarlightCondenserBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, PrismaticAnomalyMod.MOD_ID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RefractionPylonBlockEntity>> REFRACTION_PYLON =
            BLOCK_ENTITIES.register("refraction_pylon", () ->
                    BlockEntityType.Builder.of(RefractionPylonBlockEntity::new, ModBlocks.REFRACTION_PYLON.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<StarlightCondenserBlockEntity>> STARLIGHT_CONDENSER =
            BLOCK_ENTITIES.register("starlight_condenser", () ->
                    BlockEntityType.Builder.of(StarlightCondenserBlockEntity::new, ModBlocks.STARLIGHT_CONDENSER.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AuroraBrazierBlockEntity>> AURORA_BRAZIER =
            BLOCK_ENTITIES.register("aurora_brazier", () ->
                    BlockEntityType.Builder.of(AuroraBrazierBlockEntity::new, ModBlocks.AURORA_BRAZIER.get()).build(null));

    public static void register(IEventBus bus) {
        BLOCK_ENTITIES.register(bus);
    }

    private ModBlockEntities() {}
}
