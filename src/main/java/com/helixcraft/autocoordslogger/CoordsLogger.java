/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.fabricmc.api.EnvType
 *  net.fabricmc.api.Environment
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.player.LocalPlayer
 *  net.minecraft.network.chat.Component
 *  net.minecraft.resources.ResourceKey
 *  net.minecraft.world.level.Level
 *  net.minecraft.world.phys.Vec3
 */
package com.helixcraft.autocoordslogger;

import com.helixcraft.autocoordslogger.CoordsLoggerMod;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

@Environment(value=EnvType.CLIENT)
public class CoordsLogger {
    private static BufferedWriter writer;
    private static File currentLogFile;
    private static final DateTimeFormatter TIME_FORMAT;
    private static final DateTimeFormatter DATE_FORMAT;
    private static boolean debugMode;

    static {
        TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");
        DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        debugMode = false;
    }

    public static void setDebugMode(boolean enabled) {
        debugMode = enabled;
    }

    public static boolean isDebugMode() {
        return debugMode;
    }

    public static synchronized void log(LocalPlayer player, String eventName) {
        if (player == null) {
            return;
        }
        Vec3 pos = player.position();
        String dim = player.level().dimension().location().toString();
        CoordsLogger.logRaw(eventName, pos, (ResourceKey<Level>)player.level().dimension(), dim);
    }

    public static synchronized void logRaw(String eventName, Vec3 pos, ResourceKey<Level> dimension) {
        String dim = dimension.location().toString();
        CoordsLogger.logRaw(eventName, pos, dimension, dim);
    }

    private static synchronized void logRaw(String eventName, Vec3 pos, ResourceKey<Level> dimension, String dimString) {
        try {
            CoordsLogger.ensureLogFileOpen();
            String time = LocalTime.now().format(TIME_FORMAT);
            String line = String.format("[%s] [%d %d %d] [dim: %s] [EVENT: %s]", time, (int)pos.x, (int)pos.y, (int)pos.z, dimString, eventName);
            writer.write(line);
            writer.newLine();
            writer.flush();
            if (debugMode) {
                Minecraft client = Minecraft.getInstance();
                if (client.player != null) {
                    client.player.displayClientMessage((Component)Component.literal((String)("\u00a77[CoordsLogger] \u00a7e" + eventName + " \u00a77at \u00a7f" + (int)pos.x + " " + (int)pos.y + " " + (int)pos.z)), false);
                }
            }
        }
        catch (IOException e) {
            CoordsLoggerMod.LOGGER.error("Failed to write coords log", (Throwable)e);
        }
    }

    private static void ensureLogFileOpen() throws IOException {
        Minecraft client = Minecraft.getInstance();
        String serverName = CoordsLogger.getServerName(client);
        String date = LocalDate.now().format(DATE_FORMAT);
        String fileName = date + "_" + serverName + ".log";
        File logDir = new File(client.gameDirectory, "coord_logs");
        if (!logDir.exists()) {
            logDir.mkdirs();
        }
        File logFile = new File(logDir, fileName);
        if (currentLogFile == null || !currentLogFile.equals(logFile)) {
            CoordsLogger.closeWriter();
            currentLogFile = logFile;
            writer = new BufferedWriter(new FileWriter(logFile, true));
        }
    }

    private static String getServerName(Minecraft client) {
        if (client.getCurrentServer() != null) {
            String address = client.getCurrentServer().ip;
            return address.replaceAll("[^a-zA-Z0-9.-]", "_");
        }
        return "singleplayer";
    }

    public static synchronized void closeWriter() {
        if (writer != null) {
            try {
                writer.close();
            }
            catch (IOException e) {
                CoordsLoggerMod.LOGGER.error("Failed to close coords log writer", (Throwable)e);
            }
            writer = null;
        }
    }
}
