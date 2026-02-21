/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.fabricmc.api.EnvType
 *  net.fabricmc.api.Environment
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.multiplayer.ClientPacketListener
 *  net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket
 *  net.minecraft.network.protocol.game.ClientboundRespawnPacket
 *  net.minecraft.world.phys.Vec3
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.injection.At
 *  org.spongepowered.asm.mixin.injection.Inject
 *  org.spongepowered.asm.mixin.injection.callback.CallbackInfo
 */
package com.helixcraft.autocoordslogger.mixin;

import com.helixcraft.autocoordslogger.CoordsLogger;
import com.helixcraft.autocoordslogger.CoordsLoggerMod;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ClientboundRespawnPacket;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(value=EnvType.CLIENT)
@Mixin(value={ClientPacketListener.class})
public class MixinClientPlayNetworkHandler {
    @Inject(method={"handleRespawn"}, at={@At(value="HEAD")})
    private void coordlog_onDimensionChange(ClientboundRespawnPacket packet, CallbackInfo ci) {
        Minecraft client = Minecraft.getInstance();
        if (client.player != null && client.level != null && CoordsLoggerMod.lastDimension != null && !packet.commonPlayerSpawnInfo().dimension().equals(CoordsLoggerMod.lastDimension)) {
            Object eventName;
            if (CoordsLoggerMod.isDimensionChanging) {
                return;
            }
            CoordsLoggerMod.isDimensionChanging = true;
            String fromDim = CoordsLoggerMod.lastDimension.location().toString();
            String toDim = packet.commonPlayerSpawnInfo().dimension().location().toString();
            if (fromDim.equals("minecraft:overworld") && toDim.equals("minecraft:the_nether")) {
                eventName = "NETHER_PORTAL_DEPART";
                CoordsLoggerMod.pendingPortalType = "nether";
            } else if (fromDim.equals("minecraft:the_nether") && toDim.equals("minecraft:overworld")) {
                eventName = "NETHER_PORTAL_DEPART";
                CoordsLoggerMod.pendingPortalType = "nether";
            } else if (fromDim.equals("minecraft:overworld") && toDim.equals("minecraft:the_end")) {
                eventName = "END_PORTAL_DEPART";
                CoordsLoggerMod.pendingPortalType = "end";
            } else if (fromDim.equals("minecraft:the_end") && toDim.equals("minecraft:overworld")) {
                eventName = "END_PORTAL_DEPART";
                CoordsLoggerMod.pendingPortalType = "end";
            } else {
                eventName = "PORTAL_DEPART [" + fromDim.replace("minecraft:", "") + " \u2192 " + toDim.replace("minecraft:", "") + "]";
                CoordsLoggerMod.pendingPortalType = null;
            }
            CoordsLogger.log(client.player, (String)eventName);
            CoordsLoggerMod.lastDimensionChangeTime = System.currentTimeMillis();
        }
    }

    @Inject(method={"handleMovePlayer"}, at={@At(value="HEAD")})
    private void coordlog_onTeleport(ClientboundPlayerPositionPacket packet, CallbackInfo ci) {
        if (CoordsLoggerMod.isJoining) {
            CoordsLoggerMod.isJoining = false;
            return;
        }
        Minecraft client = Minecraft.getInstance();
        if (client.player != null) {
            Vec3 oldPos;
            CoordsLoggerMod.preTeleportPos = oldPos = client.player.position();
            CoordsLoggerMod.preTeleportDim = client.level.dimension();
        }
    }

    @Inject(method={"handleMovePlayer"}, at={@At(value="RETURN")})
    private void coordlog_afterTeleport(ClientboundPlayerPositionPacket packet, CallbackInfo ci) {
        Vec3 newPos;
        double dist;
        Minecraft client = Minecraft.getInstance();
        if (client.player != null && CoordsLoggerMod.preTeleportPos != null && (dist = (newPos = client.player.position()).distanceTo(CoordsLoggerMod.preTeleportPos)) > 5.0) {
            long now = System.currentTimeMillis();
            if (now - CoordsLoggerMod.lastLoginTime < 3000L) {
                return;
            }
            if (now - CoordsLoggerMod.lastDimensionChangeTime < 2000L) {
                return;
            }
            if (now - CoordsLoggerMod.lastDeathTime < 5000L) {
                CoordsLogger.log(client.player, "DEATH_RESPAWN [dist: " + (int)dist + "]");
                return;
            }
            if (CoordsLoggerMod.pendingPearlThrow && now - CoordsLoggerMod.pearlThrowTime < 10000L) {
                CoordsLogger.log(client.player, "ENDERPEARL_LAND [dist: " + (int)dist + "]");
                CoordsLoggerMod.pendingPearlThrow = false;
            } else if (client.level.dimension().location().toString().equals("minecraft:the_end") && dist > 100.0) {
                CoordsLogger.logRaw("GATEWAY_DEPART", CoordsLoggerMod.preTeleportPos, CoordsLoggerMod.preTeleportDim);
                CoordsLogger.log(client.player, "GATEWAY_ARRIVED [dist: " + (int)dist + "]");
            } else {
                CoordsLogger.logRaw("BEFORE_TP", CoordsLoggerMod.preTeleportPos, CoordsLoggerMod.preTeleportDim);
                CoordsLogger.log(client.player, "AFTER_TP [dist: " + (int)dist + "]");
            }
        }
    }
}
