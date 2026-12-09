package com.oculifelis.prismaticanomaly.entity.boss;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.entity.PartEntity;
import org.jetbrains.annotations.Nullable;

/**
 * A hit box of the Thousand Facets. The heart part sits on the gem and takes full damage while the heart is exposed;
 * the shell part covers the swarm (or the giant) and takes swarm damage. Neither is saved; the boss moves them.
 */
public class FacetsHeartPart extends PartEntity<TheThousandFacetsEntity> {
    public final boolean heart;
    private EntityDimensions size;

    public FacetsHeartPart(TheThousandFacetsEntity parent, boolean heart, float width, float height) {
        super(parent);
        this.heart = heart;
        this.size = EntityDimensions.scalable(width, height);
        refreshDimensions();
    }

    public void resize(float width, float height) {
        if (size.width() != width || size.height() != height) {
            size = EntityDimensions.scalable(width, height);
            refreshDimensions();
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    public boolean isPickable() {
        TheThousandFacetsEntity boss = getParent();
        if (!boss.isAlive() || boss.isSummoning()) return false;
        // with the heart bared, the shell steps aside so blows and shots reach the gem
        return heart || !boss.isHeartExposed();
    }

    @Override
    public @Nullable ItemStack getPickResult() {
        return getParent().getPickResult();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isInvulnerableTo(source)) return false;
        return getParent().hurtFromPart(this, source, amount);
    }

    @Override
    public boolean is(Entity entity) {
        return this == entity || getParent() == entity;
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return size;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }
}
