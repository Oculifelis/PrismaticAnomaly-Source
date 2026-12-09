package com.oculifelis.prismaticanomaly.spell;

import com.oculifelis.prismaticanomaly.config.PrismaticServerConfig;
import com.oculifelis.prismaticanomaly.entity.spell.ShatteredSelfEntity;
import com.oculifelis.prismaticanomaly.registry.ModSchools;
import io.redspace.ironsspellbooks.api.config.DefaultConfig;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.CastResult;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.ICastDataSerializable;
import io.redspace.ironsspellbooks.api.spells.SpellAnimations;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.AnimationHolder;
import io.redspace.ironsspellbooks.api.util.Utils;
import io.redspace.ironsspellbooks.capabilities.magic.RecastInstance;
import io.redspace.ironsspellbooks.capabilities.magic.RecastResult;
import io.redspace.ironsspellbooks.config.ServerConfigs;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.util.FakePlayer;

import java.util.List;
import java.util.Optional;

public final class ShatteredSelfSpell extends AbstractPrismaticSpell {
    private final DefaultConfig defaultConfig = new DefaultConfig()
            .setMinRarity(SpellRarity.LEGENDARY)
            .setSchoolResource(ModSchools.PRISMATIC_RESOURCE)
            .setMaxLevel(3)
            .setCooldownSeconds(120)
            .build();

    public ShatteredSelfSpell() {
        super("shattered_self");
        baseManaCost = 250;
        manaCostPerLevel = 50;
        baseSpellPower = 8;
        spellPowerPerLevel = 1;
        castTime = 0;
    }

    @Override public DefaultConfig getDefaultConfig() { return defaultConfig; }
    @Override public CastType getCastType() { return CastType.INSTANT; }
    @Override public AnimationHolder getCastStartAnimation() { return SpellAnimations.ANIMATION_INSTANT_CAST; }
    @Override public Optional<SoundEvent> getCastFinishSound() { return Optional.of(SoundEvents.AMETHYST_BLOCK_RESONATE); }
    @Override public int getRecastCount(int spellLevel, LivingEntity caster) { return 2; }

    /** True while {@link #canBeCastedBy} asks Iron's checks to skip the learned test for this spell. */
    private static final ThreadLocal<Boolean> SKIP_LEARNING = ThreadLocal.withInitial(() -> false);

    /**
     * Still a learnable spell on the Prismatic compass (learning it is what opens Gallery of Angles), but casting it
     * from a scroll, spellbook or any other source never needs the Manuscript.
     */
    @Override
    public boolean requiresLearning() {
        return !SKIP_LEARNING.get() && super.requiresLearning();
    }

    @Override
    public CastResult canBeCastedBy(int spellLevel, CastSource castSource, MagicData playerMagicData, Player player) {
        if (castSource == CastSource.SCROLL) {
            // Iron's refuses scrolls for spells with recasts; the shards' recast works the same from a scroll
            if (ServerConfigs.DISABLE_ADVENTURE_MODE_CASTING.get() && player instanceof ServerPlayer serverPlayer
                    && serverPlayer.gameMode.getGameModeForPlayer() == GameType.ADVENTURE) {
                return new CastResult(CastResult.Type.FAILURE,
                        Component.translatable("ui.irons_spellbooks.cast_error_adventure").withStyle(ChatFormatting.RED));
            }
            return new CastResult(CastResult.Type.SUCCESS);
        }
        SKIP_LEARNING.set(true);
        try {
            return super.canBeCastedBy(spellLevel, castSource, playerMagicData, player);
        } finally {
            SKIP_LEARNING.set(false);
        }
    }

    private static int durationTicks(int spellLevel) {
        return PrismaticServerConfig.SHATTERED_SELF_DURATION.get() + 5 * Math.max(0, spellLevel - 1);
    }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        return List.of(
                Component.translatable("ui.irons_spellbooks.duration", Utils.stringTruncation(durationTicks(spellLevel) / 20.0, 2) + "s"),
                Component.translatable("ui.irons_spellbooks.damage", Utils.stringTruncation(getScaledDamage(spellLevel, caster, 0.25F), 1)));
    }

    @Override
    public boolean checkPreCastConditions(Level level, int spellLevel, LivingEntity entity, MagicData playerMagicData) {
        if (!(entity instanceof Player player) || entity instanceof FakePlayer || !player.isAlive() || player.isSpectator()) return false;
        if (entity instanceof ServerPlayer serverPlayer) {
            ShatteredSelfEntity form = ShatteredSelfEntity.active(serverPlayer);
            return form == null || form.phase() != ShatteredSelfEntity.REFORM;
        }
        return true;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource source, MagicData magic) {
        if (entity instanceof ServerPlayer player && !(player instanceof FakePlayer) && !player.isSpectator()) {
            ShatteredSelfEntity form = ShatteredSelfEntity.active(player);
            if (form != null) {
                form.reform();
            } else if (ShatteredSelfEntity.start(player, durationTicks(spellLevel), getScaledDamage(spellLevel, player, 1.0F))) {
                int ticks = durationTicks(spellLevel) + ShatteredSelfEntity.CRACK_TICKS;
                magic.getPlayerRecasts().addRecast(new RecastInstance(getSpellId(), spellLevel, 2, ticks, source, null), magic);
            }
        }
        super.onCast(level, spellLevel, entity, source, magic);
    }

    @Override
    public void onRecastFinished(ServerPlayer player, RecastInstance instance, RecastResult result, ICastDataSerializable data) {
        ShatteredSelfEntity form = ShatteredSelfEntity.active(player);
        if (form != null) {
            if (result == RecastResult.DEATH || !player.isAlive()) form.finish();
            else form.reform();
        }
    }
}
