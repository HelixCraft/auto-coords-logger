/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.fabricmc.api.EnvType
 *  net.fabricmc.api.Environment
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.player.LocalPlayer
 *  net.minecraft.world.damagesource.DamageSource
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.entity.player.Player
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.injection.At
 *  org.spongepowered.asm.mixin.injection.Inject
 *  org.spongepowered.asm.mixin.injection.callback.CallbackInfo
 */
package com.helixcraft.autocoordslogger.mixin;

import com.helixcraft.autocoordslogger.CoordsLogger;
import com.helixcraft.autocoordslogger.CoordsLoggerMod;
import java.util.UUID;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(value=EnvType.CLIENT)
@Mixin(value={LocalPlayer.class})
public class MixinClientPlayerEntity {
    private float lastHealth = 20.0f;

    @Inject(method={"tick"}, at={@At(value="HEAD")})
    private void coordlog_checkHealthChanges(CallbackInfo ci) {
        LocalPlayer player = (LocalPlayer)(Object)this;
        Minecraft client = Minecraft.getInstance();
        if (client.player != player) {
            return;
        }
        float currentHealth = player.getHealth();
        if (currentHealth != this.lastHealth) {
            Entity entity;
            DamageSource source;
            if (this.lastHealth > 0.0f && currentHealth <= 0.0f) {
                CoordsLogger.log(player, "DEATH");
                CoordsLoggerMod.lastDeathTime = System.currentTimeMillis();
            } else if (currentHealth < this.lastHealth && (source = player.getLastDamageSource()) != null && (entity = source.getEntity()) instanceof Player) {
                Player attacker = (Player)entity;
                long now = System.currentTimeMillis();
                UUID attackerId = attacker.getUUID();
                CoordsLoggerMod.PvpTracker tracker = CoordsLoggerMod.attackedByPlayers.get(attackerId);
                if (tracker == null || now - tracker.lastHitTime > 20000L) {
                    CoordsLoggerMod.attackedByPlayers.put(attackerId, new CoordsLoggerMod.PvpTracker(attackerId, now));
                    CoordsLogger.log(player, "PVP_START [attacked by: " + attacker.getName().getString() + "]");
                }
            }
            this.lastHealth = currentHealth;
        }
    }
}
