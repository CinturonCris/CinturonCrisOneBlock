package org.CinturonCris.plugin.util;

import com.hypixel.hytale.server.core.Constants;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;

public class FileUtils {

    public static String MAIN_PATH = Constants.UNIVERSE_PATH.resolve("CinturonCrisOneblock").toAbsolutePath().toString();
    public static String PROTECCIONES_PATH = MAIN_PATH + File.separator + "Protecciones.json";
    public static String NAMES_CACHE_PATH = MAIN_PATH + File.separator + "NameCache.json";
    public static String MEMBERS_PATH = MAIN_PATH + File.separator + "Miembros.json";
    public static String PENDING_BLOCKS_PATH = MAIN_PATH + File.separator + "PendingBlocks.json";
    public static String PLAYERS_RECEIVED_INITIAL_BLOCK_PATH = MAIN_PATH + File.separator + "PlayersReceivedInitialBlock.json";
    public static String MONEY_PATH = MAIN_PATH + File.separator + "data" + File.separator + "money.json";

    public static void ensureDirectory(String path){
        var file = new File(path);
        if (!file.exists()) {
            file.mkdirs();
        }
    }

    public static void ensureMainDirectory(){
        ensureDirectory(MAIN_PATH);
    }

    public static File ensureFile(String path, String defaultContent){
        var file = new File(path);
        if (!file.exists()) {
            try {
                file.createNewFile();
                var writer = new FileWriter(file);
                writer.write(defaultContent);
                writer.close();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return file;
    }
}
