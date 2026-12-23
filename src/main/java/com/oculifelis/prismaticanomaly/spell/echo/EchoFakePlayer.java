package com.oculifelis.prismaticanomaly.spell.echo;

import com.mojang.authlib.GameProfile;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

/**
 * The invisible stand-in that performs each copied action for one echo. It never joins the
 * level, holds only copies of the owner's items, and is invulnerable like every FakePlayer.
 */
public class EchoFakePlayer extends FakePlayer {
    private final UUID ownerUuid;
    private final int side;
    private final float damageShare;

    public EchoFakePlayer(ServerLevel level, ServerPlayer owner, int side, float damageShare) {
        super(level, new GameProfile(
                UUID.nameUUIDFromBytes(("prismatic_echo:" + owner.getUUID() + ":" + side).getBytes(StandardCharsets.UTF_8)),
                "Chromatic Echo"));
        this.ownerUuid = owner.getUUID();
        this.side = side;
        this.damageShare = damageShare;
        com.oculifelis.prismaticanomaly.spell.CasterRules.standIn(getUUID(), ownerUuid);
    }

    public UUID getOwnerUuid() {
        return ownerUuid;
    }

    public int getSide() {
        return side;
    }

    public float getDamageShare() {
        return damageShare;
    }

    public void setAttackStrengthTicks(int ticks) {
        this.attackStrengthTicker = ticks;
    }

    public void setUseItemRemainingTicks(int ticks) {
        this.useItemRemaining = ticks;
    }

    /** Puts the stand-in at its echo, aimed at {@code target}, carrying copies of the owner's things. */
    public void mirror(ServerPlayer owner, Vec3 feet, Vec3 target) {
        GameType ownerMode = owner.gameMode.getGameModeForPlayer();
        if (this.gameMode.getGameModeForPlayer() != ownerMode) {
            // Initialize the stand-in without a player-list update for an unlisted player.
            CompoundTag mode = new CompoundTag();
            mode.putInt("playerGameType", ownerMode.getId());
            this.loadGameTypes(mode);
        }
        this.setPose(owner.getPose());
        this.setShiftKeyDown(owner.isShiftKeyDown());
        this.setSprinting(owner.isSprinting());
        this.setOnGround(owner.onGround());
        this.fallDistance = owner.fallDistance;

        double eyeY = feet.y + owner.getEyeHeight();
        double dx = target.x - feet.x;
        double dy = target.y - eyeY;
        double dz = target.z - feet.z;
        double horiz = Math.sqrt(dx * dx + dz * dz);
        float yaw = horiz < 1.0E-4D ? owner.getYRot() : (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0F;
        float pitch = (float) (-(Mth.atan2(dy, horiz) * Mth.RAD_TO_DEG));
        this.moveTo(feet.x, feet.y, feet.z, yaw, pitch);
        this.setYHeadRot(yaw);
        this.yBodyRot = yaw;
        this.yHeadRotO = yaw;
        this.yBodyRotO = yaw;
        this.xRotO = pitch;
        this.yRotO = yaw;
        this.setDeltaMovement(owner.getDeltaMovement());

        this.getAttributes().assignAllValues(owner.getAttributes());

        Inventory mine = this.getInventory();
        Inventory theirs = owner.getInventory();
        for (int i = 0; i < mine.getContainerSize(); i++) {
            mine.setItem(i, theirs.getItem(i).copy());
        }
        mine.selected = theirs.selected;
        this.stopUsingItem();
    }
}
