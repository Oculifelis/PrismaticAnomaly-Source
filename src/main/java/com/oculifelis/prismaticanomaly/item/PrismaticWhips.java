package com.oculifelis.prismaticanomaly.item;

import com.fundamentum.whip.WhipCordFx;
import com.fundamentum.whip.WhipDefinition;
import com.fundamentum.whip.WhipFx;
import com.fundamentum.whip.WhipHit;
import com.fundamentum.whip.WhipHooks;
import com.fundamentum.whip.Whips;
import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.datamap.PrismaticGearData;
import com.oculifelis.prismaticanomaly.registry.ModItems;
import com.oculifelis.prismaticanomaly.registry.ModParticles;
import com.oculifelis.prismaticanomaly.spell.PrismaticSynergyHandler;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

@EventBusSubscriber(modid = PrismaticAnomalyMod.MOD_ID)
public final class PrismaticWhips {
    public static final int[] COLORS = {0xFFE683, 0xFF8B4D, 0xFF4B76, 0xF966D4, 0xA262FF, 0x51DBFF, 0x5FFFC5};
    private static final Map<ServerLevel, List<CuttingArc>> ARCS = new WeakHashMap<>();

    private PrismaticWhips() {}

    public static void register() {
        Whips.register(ModItems.STARTHREAD_WHIP.getId(), definition("starthread_whip", 4.75, 6, 1, 0.045F,
                new WhipHooks() {
                    @Override public void landed(WhipHit hit, boolean hurt) { mark(hit, hurt); }
                    @Override public void crack(ServerPlayer player, ItemStack stack, WhipDefinition whip, Vec3 tip) {
                        int ticks = PrismaticGearData.of(stack).arcTicks();
                        if (ticks <= 0) return;
                        Vec3 side = new Vec3(player.getLookAngle().z, 0, -player.getLookAngle().x).normalize();
                        if (side.lengthSqr() < 0.01) side = new Vec3(1, 0, 0);
                        ARCS.computeIfAbsent(player.serverLevel(), level -> new ArrayList<>()).add(
                                new CuttingArc(player.getUUID(), tip, side, player.serverLevel().getGameTime() + ticks, new HashSet<>()));
                        Vec3 last = null;
                        for (int i = 0; i <= 10; i++) {
                            double fraction = i / 10.0;
                            Vec3 next = tip.add(side.scale((fraction - 0.5) * 2.6)).add(0, 0.35 * Math.sin(Math.PI * fraction), 0);
                            if (last != null) WhipFx.beam(player.serverLevel(), last, next, 0xB5A5D9FF, 0.07F, ticks, false);
                            last = next;
                        }
                    }
                }));
        Whips.register(ModItems.PRISM_CHAIN_WHIP.getId(), definition("prism_chain_whip", 5.7, 7, 1, 0.13F,
                new WhipHooks() {
                    @Override
                    public void landed(WhipHit hit, boolean hurt) {
                        if (!mark(hit, hurt)) return;
                        LivingEntity other = WhipFx.nearestHostile(hit.player, hit.contact,
                                PrismaticGearData.of(hit.stack).chainRange(), hit.target);
                        if (other != null) strike(hit, other, hit.damage * 0.5F, 0xFF64E9FF);
                    }
                }));
        Whips.register(ModItems.CHOIR_LASH_WHIP.getId(), definition("choir_lash_whip", 6.1, 8, 3, 0.11F,
                new WhipHooks() {
                    @Override
                    public void landed(WhipHit hit, boolean hurt) {
                        if (!mark(hit, hurt) || !hit.crit) return;
                        var look = hit.player.getLookAngle();
                        var start = hit.player.getEyePosition();
                        int count = 0;
                        int limit = PrismaticGearData.of(hit.stack).splitCount();
                        for (var enemy : WhipFx.hostilesNear(hit.player, hit.contact, 7.0)) {
                            if (count >= limit) break;
                            if (enemy == hit.target || !hit.player.hasLineOfSight(enemy)
                                    || enemy.getBoundingBox().getCenter().subtract(start).normalize().dot(look) < 0.32) continue;
                            strike(hit, enemy, hit.damage * 0.40F, 0xFF000000 | COLORS[count % COLORS.length]);
                            count++;
                        }
                        for (int i = count; i < limit; i++) {
                            Vec3 end = hit.contact.add(look.yRot((i - limit / 2F) * 0.20F).scale(1.8)).add(0, (i % 3 - 1) * 0.36, 0);
                            WhipFx.beam(hit.player.serverLevel(), hit.contact, end,
                                    0xDA000000 | COLORS[i % COLORS.length], 0.11F, 9, true);
                        }
                    }
                }));
    }

    private static WhipDefinition definition(String id, double length, double damage, int strands, float width, WhipHooks hooks) {
        return WhipDefinition.builder(PrismaticAnomalyMod.id(id))
                .tuning(tuning -> {
                    tuning.length(length).damage(damage).strands(strands).strandSpread(11);
                    if (strands > 1) tuning.tipFraction(0.23).crackSpeed(18);
                    return tuning;
                })
                .texture(PrismaticAnomalyMod.id("textures/entity/whip/" + id + ".png"))
                .color(0xFFFFFFFF).tipColor(0xFFFFFFFF).width(width, width * 0.42F)
                .coiled().handleEnd(11.5F, 4.5F)
                .cordFx(WhipCordFx.GLOW).glow(0).hooks(hooks)
                .particles((level, strand, segment, along, pos, speed, random) -> {
                    if (speed > 0.7 && random.nextInt(18) == 0) {
                        level.addParticle(ModParticles.STAR_SPARK.get(), pos.x, pos.y, pos.z, 0, 0.04, 0);
                    }
                }).build();
    }

    private static boolean mark(WhipHit hit, boolean hurt) {
        if (!hurt || hit.living() == null) return false;
        PrismaticSynergyHandler.applyRefraction(hit.living(), 100, 1);
        return true;
    }

    private static void strike(WhipHit hit, LivingEntity victim, float damage, int color) {
        var level = hit.player.serverLevel();
        Vec3 point = victim.getBoundingBox().getCenter();
        WhipFx.beam(level, hit.contact, point, color, 0.12F, 9, true);
        if (victim.hurt(level.damageSources().playerAttack(hit.player), damage)) {
            PrismaticSynergyHandler.applyRefraction(victim, 100, 1);
        }
    }

    @SubscribeEvent
    public static void tickArcs(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        List<CuttingArc> arcs = ARCS.get(level);
        if (arcs == null) return;
        arcs.removeIf(arc -> {
            if (level.getGameTime() >= arc.ends() || !(level.getEntity(arc.owner()) instanceof ServerPlayer owner)) return true;
            for (var target : WhipFx.hostilesNear(owner, arc.center(), 1.65)) {
                Vec3 offset = target.getBoundingBox().getCenter().subtract(arc.center());
                Vec3 nearest = arc.center().add(arc.axis().scale(Math.max(-1.3, Math.min(1.3, offset.dot(arc.axis())))));
                if (target.getBoundingBox().inflate(0.24).contains(nearest) && arc.hit().add(target.getId())
                        && target.hurt(level.damageSources().playerAttack(owner), 3.0F)) {
                    PrismaticSynergyHandler.applyRefraction(target, 100, 1);
                }
            }
            return false;
        });
        if (arcs.isEmpty()) ARCS.remove(level);
    }

    private record CuttingArc(java.util.UUID owner, Vec3 center, Vec3 axis, long ends, Set<Integer> hit) {}
}
