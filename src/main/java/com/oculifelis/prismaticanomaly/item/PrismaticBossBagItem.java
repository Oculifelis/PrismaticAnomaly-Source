package com.oculifelis.prismaticanomaly.item;

import com.fundamentum.bossbag.BossBagItem;
import com.oculifelis.prismaticanomaly.registry.ModParticles;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.joml.Vector3f;

/**
 * The bag a rift boss leaves (Fundamentum boss bags, {@code data/prismatic_anomaly/fundamentum/boss_bags}). It has
 * the enchantment glint in the inventory, and on the ground it gives off a slow rising ring of colour-cycling motes with
 * the odd star spark, so a dropped bag is easy to spot.
 */
public class PrismaticBossBagItem extends BossBagItem {
    /** Puff colours when opened: violet, cyan, magenta, gold. */
    private static final int[] PUFF = {0xA844FF, 0x44E8FF, 0xFF44C8, 0xFFD46A};

    public PrismaticBossBagItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        var result = super.use(level, player, hand);
        // Opening the last bag can put the first reward straight into its hand slot.
        // Returning the consumed stack would let vanilla clear that reward again.
        return new InteractionResultHolder<>(result.getResult(), player.getItemInHand(hand));
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public int[] colours(ItemStack bag) {
        return PUFF;
    }

    @Override
    public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
        Level level = entity.level();
        if (level.isClientSide() && (entity.tickCount & 1) == 0) {
            RandomSource r = level.getRandom();
            float t = (level.getGameTime() + entity.getId() * 7L) * 0.02F;
            for (int i = 0; i < 2; i++) {
                float hue = (t + i * 0.5F + r.nextFloat() * 0.08F) % 1.0F;
                int rgb = Mth.hsvToRgb(hue, 0.7F, 1.0F);
                Vector3f c = new Vector3f(((rgb >> 16) & 255) / 255F, ((rgb >> 8) & 255) / 255F, (rgb & 255) / 255F);
                double a = t * 6.0 + i * Math.PI;
                double x = entity.getX() + Math.cos(a) * 0.32;
                double z = entity.getZ() + Math.sin(a) * 0.32;
                double y = entity.getY() + 0.15 + r.nextDouble() * 0.35;
                level.addParticle(new DustParticleOptions(c, 0.8F), x, y, z, 0.0, 0.02, 0.0);
            }
            if (r.nextInt(10) == 0) {
                level.addParticle(ModParticles.STAR_SPARK.get(), entity.getX() + (r.nextDouble() - 0.5) * 0.5,
                    entity.getY() + 0.3 + r.nextDouble() * 0.4, entity.getZ() + (r.nextDouble() - 0.5) * 0.5, 0.0, 0.03, 0.0);
            }
        }
        return false;
    }
}
