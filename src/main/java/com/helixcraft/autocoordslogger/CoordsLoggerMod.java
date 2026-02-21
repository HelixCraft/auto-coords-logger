/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.mojang.brigadier.CommandDispatcher
 *  com.mojang.brigadier.builder.LiteralArgumentBuilder
 *  com.mojang.brigadier.context.CommandContext
 *  net.fabricmc.api.ClientModInitializer
 *  net.fabricmc.api.EnvType
 *  net.fabricmc.api.Environment
 *  net.fabricmc.fabric.api.client.command.v2.ClientCommandManager
 *  net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback
 *  net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource
 *  net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
 *  net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents
 *  net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents
 *  net.fabricmc.fabric.api.event.player.AttackEntityCallback
 *  net.fabricmc.fabric.api.event.player.UseItemCallback
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.player.LocalPlayer
 *  net.minecraft.commands.CommandBuildContext
 *  net.minecraft.core.BlockPos
 *  net.minecraft.network.chat.Component
 *  net.minecraft.resources.ResourceKey
 *  net.minecraft.world.InteractionResult
 *  net.minecraft.world.entity.player.Player
 *  net.minecraft.world.item.ItemStack
 *  net.minecraft.world.item.Items
 *  net.minecraft.world.level.Level
 *  net.minecraft.world.phys.Vec3
 *  org.slf4j.Logger
 *  org.slf4j.LoggerFactory
 */
package com.helixcraft.autocoordslogger;

import com.helixcraft.autocoordslogger.CoordsLogger;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import java.util.HashMap;
import java.util.UUID;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Environment(value=EnvType.CLIENT)
public class CoordsLoggerMod
implements ClientModInitializer {
    public static final String MOD_ID = "auto-coords-logger";
    public static final Logger LOGGER = LoggerFactory.getLogger((String)"auto-coords-logger");
    public static ResourceKey<Level> lastDimension = null;
    public static Vec3 preTeleportPos = null;
    public static ResourceKey<Level> preTeleportDim = null;
    public static boolean pendingPearlThrow = false;
    public static long pearlThrowTime = 0L;
    public static long lastLoginTime = 0L;
    public static long lastDeathTime = 0L;
    public static long lastDimensionChangeTime = 0L;
    public static boolean isJoining = false;
    public static boolean isDimensionChanging = false;
    public static String pendingPortalType = null;
    public static BlockPos lastSpawnPos = null;
    public static long lastBedClickTime = 0L;
    public static final HashMap<UUID, PvpTracker> attackedPlayers = new HashMap();
    public static final HashMap<UUID, PvpTracker> attackedByPlayers = new HashMap();
    public static final long LOGIN_TELEPORT_GRACE_PERIOD = 3000L;
    public static final long DEATH_RESPAWN_GRACE_PERIOD = 5000L;
    public static final long DIMENSION_CHANGE_GRACE_PERIOD = 2000L;
    public static final long PVP_COOLDOWN = 20000L;

    public void onInitializeClient() {
        LOGGER.info("AutoCoordsLogger initialized!");
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> this.registerCommands((CommandDispatcher<FabricClientCommandSource>)dispatcher, registryAccess));
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            isJoining = true;
            client.execute(() -> {
                if (client.player != null) {
                    CoordsLogger.log(client.player, "LOGIN");
                    lastDimension = client.level.dimension();
                    lastLoginTime = System.currentTimeMillis();
                }
            });
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            if (client.player != null) {
                CoordsLogger.log(client.player, "LOGOUT");
            }
            CoordsLogger.closeWriter();
            attackedPlayers.clear();
        });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            String myName;
            Minecraft client = Minecraft.getInstance();
            if (client.player == null) {
                return;
            }
            String text = message.getString();
            if (CoordsLoggerMod.containsPlayerKillPattern(text, myName = client.getUser().getName())) {
                String victim = CoordsLoggerMod.extractVictim(text, myName);
                CoordsLogger.log(client.player, "PVP_KILL [victim: " + victim + "]");
            }
        });
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (entity instanceof Player) {
                Player target = (Player)entity;
                if (player instanceof LocalPlayer) {
                    LocalPlayer cp = (LocalPlayer)player;
                    if (world.isClientSide) {
                        long now = System.currentTimeMillis();
                        UUID targetId = target.getUUID();
                        PvpTracker tracker = attackedPlayers.get(targetId);
                        if (tracker == null || now - tracker.lastHitTime > 20000L) {
                            attackedPlayers.put(targetId, new PvpTracker(targetId, now));
                            CoordsLogger.log(cp, "PVP_START [target: " + target.getName().getString() + "]");
                        }
                    }
                }
            }
            return InteractionResult.PASS;
        });
        UseItemCallback.EVENT.register((player, world, hand) -> {
            if (!world.isClientSide) {
                return InteractionResult.PASS;
            }
            ItemStack stack = player.getItemInHand(hand);
            if (stack.is(Items.ENDER_PEARL)) {
                CoordsLogger.log((LocalPlayer)player, "ENDERPEARL_THROWN");
                pendingPearlThrow = true;
                pearlThrowTime = System.currentTimeMillis();
            }
            return InteractionResult.PASS;
        });
        ClientTickEvents.START_CLIENT_TICK.register(client -> {
            if (client.player == null || client.level == null) {
                return;
            }
            ResourceKey currentDim = client.level.dimension();
            if (lastDimension != null && !currentDim.equals(lastDimension)) {
                String portalType;
                String string = portalType = pendingPortalType != null ? pendingPortalType : "PORTAL";
                String eventName = portalType.equals("nether") ? "NETHER_PORTAL_ARRIVED" : (portalType.equals("end") ? "END_PORTAL_ARRIVED" : "PORTAL_ARRIVE [from: " + String.valueOf(lastDimension.location()) + "]");
                CoordsLogger.log(client.player, eventName);
                lastDimension = currentDim;
                isDimensionChanging = false;
                pendingPortalType = null;
            } else if (lastDimension == null) {
                lastDimension = currentDim;
            }
        });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.level == null) {
                return;
            }
            if (client.level.getGameTime() % 200L == 0L) {
                long now = System.currentTimeMillis();
                attackedPlayers.entrySet().removeIf(entry -> now - ((PvpTracker)entry.getValue()).lastHitTime > 60000L);
                attackedByPlayers.entrySet().removeIf(entry -> now - ((PvpTracker)entry.getValue()).lastHitTime > 60000L);
            }
        });
        Runtime.getRuntime().addShutdownHook(new Thread(() -> CoordsLogger.closeWriter()));
    }

    private void registerCommands(CommandDispatcher<FabricClientCommandSource> dispatcher, CommandBuildContext registryAccess) {
        dispatcher.register((LiteralArgumentBuilder)((LiteralArgumentBuilder)ClientCommandManager.literal((String)"coordslogger").then(ClientCommandManager.literal((String)"debug").executes(this::toggleDebug))).executes(this::showStatus));
    }

    private int showStatus(CommandContext<FabricClientCommandSource> context) {
        boolean debugMode = CoordsLogger.isDebugMode();
        ((FabricClientCommandSource)context.getSource()).sendFeedback((Component)Component.literal((String)("\u00a77[CoordsLogger] Debug mode: " + (debugMode ? "\u00a7aENABLED" : "\u00a7cDISABLED"))));
        ((FabricClientCommandSource)context.getSource()).sendFeedback((Component)Component.literal((String)"\u00a77Use \u00a7e/coordslogger debug \u00a77to toggle"));
        return 1;
    }

    private int toggleDebug(CommandContext<FabricClientCommandSource> context) {
        boolean newState = !CoordsLogger.isDebugMode();
        CoordsLogger.setDebugMode(newState);
        ((FabricClientCommandSource)context.getSource()).sendFeedback((Component)Component.literal((String)("\u00a77[CoordsLogger] Debug mode " + (newState ? "\u00a7aENABLED" : "\u00a7cDISABLED"))));
        if (newState) {
            ((FabricClientCommandSource)context.getSource()).sendFeedback((Component)Component.literal((String)"\u00a77Events will now be shown in chat"));
        } else {
            ((FabricClientCommandSource)context.getSource()).sendFeedback((Component)Component.literal((String)"\u00a77Events will only be logged to file"));
        }
        return 1;
    }

    private static boolean containsPlayerKillPattern(String message, String playerName) {
        String[] killPatterns;
        String[] stringArray = killPatterns = new String[]{" was slain by " + playerName, " was shot by " + playerName, " was killed by " + playerName, " was blown up by " + playerName, " was fireballed by " + playerName, " was pummeled by " + playerName, " was impaled by " + playerName};
        int n = killPatterns.length;
        int n2 = 0;
        while (n2 < n) {
            String pattern = stringArray[n2];
            if (message.contains(pattern)) {
                return true;
            }
            ++n2;
        }
        return false;
    }

    private static String extractVictim(String message, String playerName) {
        int endIndex = message.indexOf(" was ");
        if (endIndex > 0) {
            return message.substring(0, endIndex).trim();
        }
        return "unknown";
    }

    public static class PvpTracker {
        public UUID playerId;
        public long lastHitTime;

        public PvpTracker(UUID playerId, long lastHitTime) {
            this.playerId = playerId;
            this.lastHitTime = lastHitTime;
        }
    }
}
