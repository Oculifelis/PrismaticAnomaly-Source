package com.oculifelis.prismaticanomaly.spell;

import com.oculifelis.prismaticanomaly.entity.spell.tertiary.SanctumSigilEntity;
import com.oculifelis.prismaticanomaly.registry.ModSchools;
import com.oculifelis.prismaticanomaly.registry.ModSounds;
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
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Optional;

/**
 * Sanctum Sigil: a guarding ring at the caster's feet that stores what it stops and pays it back as bolts. Cast again
 * while it holds to end it early and fire the lit glyphs at once.
 */
public class SanctumSigilSpell extends AbstractPrismaticSpell {
    private final DefaultConfig defaultConfig = new DefaultConfig()
            .setMinRarity(SpellRarity.RARE)
            .setSchoolResource(ModSchools.PRISMATIC_RESOURCE)
            .setMaxLevel(5)
            .setCooldownSeconds(24)
            .build();

    public SanctumSigilSpell() {
        super(SanctumSigilEntity.SPELL);
        this.baseManaCost = 70;
        this.manaCostPerLevel = 10;
        this.baseSpellPower = 3;
        this.spellPowerPerLevel = 1;
        this.castTime = 0;
    }

    @Override public DefaultConfig getDefaultConfig() { return defaultConfig; }
    @Override public CastType getCastType() { return CastType.INSTANT; }
    @Override public Optional<SoundEvent> getCastFinishSound() { return Optional.of(ModSounds.STARSHARD_CHIME.get()); }
    @Override public AnimationHolder getCastStartAnimation() { return SpellAnimations.ANIMATION_INSTANT_CAST; }
    @Override public int getRecastCount(int spellLevel, LivingEntity caster) { return 2; }

    @Override
    public CastResult canBeCastedBy(int spellLevel, CastSource castSource, MagicData playerMagicData, Player player) {
        if (castSource == CastSource.SCROLL) {
            // Iron's refuses scrolls for spells with recasts; casting the scroll again releases the sigil the same way
            if (ServerConfigs.DISABLE_ADVENTURE_MODE_CASTING.get() && player instanceof ServerPlayer serverPlayer
                    && serverPlayer.gameMode.getGameModeForPlayer() == GameType.ADVENTURE) {
                return new CastResult(CastResult.Type.FAILURE,
                        Component.translatable("ui.irons_spellbooks.cast_error_adventure").withStyle(ChatFormatting.RED));
            }
            return new CastResult(CastResult.Type.SUCCESS);
        }
        return super.canBeCastedBy(spellLevel, castSource, playerMagicData, player);
    }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        return List.of(
                Component.translatable("ui.prismatic_anomaly.sigil_radius", Utils.stringTruncation(SanctumSigilEntity.radiusAt(spellLevel), 2)),
                Component.translatable("ui.irons_spellbooks.duration", Utils.stringTruncation(SanctumSigilEntity.durationAt(spellLevel) / 20.0, 1) + "s"),
                Component.translatable("ui.prismatic_anomaly.glyph_bolt", Utils.stringTruncation(getScaledDamage(spellLevel, caster), 1)));
    }

    private float getScaledDamage(int spellLevel, LivingEntity caster) {
        return getScaledDamage(spellLevel, caster, 1.0F);
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource source, MagicData magic) {
        if (level instanceof ServerLevel server) {
            SanctumSigilEntity live = SanctumSigilEntity.active(entity);
            if (live != null && entity instanceof ServerPlayer) {
                live.release(server, true);
            } else {
                SanctumSigilEntity.place(server, entity, spellLevel, getScaledDamage(spellLevel, entity));
                if (entity instanceof ServerPlayer) {
                    magic.getPlayerRecasts().addRecast(new RecastInstance(getSpellId(), spellLevel, getRecastCount(spellLevel, entity),
                            SanctumSigilEntity.durationAt(spellLevel), source, null), magic);
                }
            }
        }
        super.onCast(level, spellLevel, entity, source, magic);
    }

    @Override
    public void onRecastFinished(ServerPlayer player, RecastInstance instance, RecastResult result, ICastDataSerializable data) {
        if (result == RecastResult.COUNTERSPELL || result == RecastResult.DEATH) {
            SanctumSigilEntity live = SanctumSigilEntity.active(player);
            if (live != null && player.level() instanceof ServerLevel server) live.release(server, false);
        }
        super.onRecastFinished(player, instance, result, data);
    }
}
