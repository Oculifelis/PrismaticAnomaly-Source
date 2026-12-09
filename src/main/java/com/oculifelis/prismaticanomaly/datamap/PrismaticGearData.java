package com.oculifelis.prismaticanomaly.datamap;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.item.ItemStack;

public record PrismaticGearData(double chainRange, int splitCount, int arcTicks, int sparkCooldown, double wardRange,
                                float fistDamage, float fistSpeed, float fistRange,
                                int shardSplitCount, float shardFanDegrees, float shardSplitDamageShare) {
    public static final Codec<PrismaticGearData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.doubleRange(0, 24).optionalFieldOf("chain_range", 5.0).forGetter(PrismaticGearData::chainRange),
            Codec.intRange(0, 14).optionalFieldOf("split_count", 7).forGetter(PrismaticGearData::splitCount),
            Codec.intRange(0, 100).optionalFieldOf("arc_ticks", 20).forGetter(PrismaticGearData::arcTicks),
            Codec.intRange(1, 600).optionalFieldOf("spark_cooldown", 80).forGetter(PrismaticGearData::sparkCooldown),
            Codec.doubleRange(0, 40).optionalFieldOf("ward_range", 12.0).forGetter(PrismaticGearData::wardRange),
            Codec.floatRange(0, 1000).optionalFieldOf("fist_damage", 10.0F).forGetter(PrismaticGearData::fistDamage),
            Codec.floatRange(0.1F, 6).optionalFieldOf("fist_speed", 1.6F).forGetter(PrismaticGearData::fistSpeed),
            Codec.floatRange(1, 48).optionalFieldOf("fist_range", 10.0F).forGetter(PrismaticGearData::fistRange),
            Codec.intRange(0, 9).optionalFieldOf("shard_split_count", 3).forGetter(PrismaticGearData::shardSplitCount),
            Codec.floatRange(0, 180).optionalFieldOf("shard_fan_degrees", 40.0F).forGetter(PrismaticGearData::shardFanDegrees),
            Codec.floatRange(0, 2).optionalFieldOf("shard_split_damage_share", 0.5F).forGetter(PrismaticGearData::shardSplitDamageShare)
    ).apply(instance, PrismaticGearData::new));

    private static final PrismaticGearData DEFAULT = new PrismaticGearData(5, 7, 20, 80, 12, 10.0F, 1.6F, 10.0F, 3, 40.0F, 0.5F);

    public static PrismaticGearData of(ItemStack stack) {
        var settings = stack.getItemHolder().getData(PrismaticDataMaps.GEAR);
        return settings == null ? DEFAULT : settings;
    }
}
