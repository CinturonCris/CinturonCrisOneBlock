package org.CinturonCris.plugin.util;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.File;
import java.io.FileReader;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

public class MessageConfig {
    
    private static MessageConfig instance;
    private JsonObject config;
    
    private MessageConfig() {
        loadConfig();
    }
    
    public static MessageConfig getInstance() {
        if (instance == null) {
            instance = new MessageConfig();
        }
        return instance;
    }
    
    private void loadConfig() {
        try {
            FileUtils.ensureMainDirectory();
            File configFile = new File(FileUtils.MAIN_PATH + File.separator + "messages.json");
            
            if (!configFile.exists()) {
                try (var inputStream = getClass().getClassLoader().getResourceAsStream("messages.json")) {
                    if (inputStream != null) {
                        Files.copy(inputStream, configFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
                    }
                }
            }
            
            if (configFile.exists()) {
                try (FileReader reader = new FileReader(configFile)) {
                    config = JsonParser.parseReader(reader).getAsJsonObject();
                }
            } else {
                config = createDefaultConfig();
            }
        } catch (Exception e) {
            e.printStackTrace();
            config = createDefaultConfig();
        }
    }
    
    private JsonObject createDefaultConfig() {
        JsonObject defaultConfig = new JsonObject();
        
        JsonObject prefix = new JsonObject();
        prefix.addProperty("bracketColor", "FFFFFF");
        prefix.addProperty("textColor", "800080"); 
        prefix.addProperty("text", "ONEBLOCK");
        defaultConfig.add("prefix", prefix);
        
        JsonObject colors = new JsonObject();
        colors.addProperty("error", "FF5555");
        colors.addProperty("success", "55FF55");
        colors.addProperty("info", "FFFFFF");
        colors.addProperty("warning", "FFAA00");
        defaultConfig.add("colors", colors);

        JsonObject messages = new JsonObject();
        messages.addProperty("command_only_players", "This command can only be used by players.");
        messages.addProperty("world_not_loaded", "Oneblock world (%s) is not loaded. Create it with: worlds add %s --gen=Void");
        messages.addProperty("cannot_break_another_island", "You cannot break blocks in another player's island. Build limit: 100x100 around your oneblock.");
        messages.addProperty("teleported_to_island", "Teleported to your oneblock island! Break the block to progress.");
        messages.addProperty("could_not_teleport", "Could not teleport: %s");
        messages.addProperty("you_are_not_in_world", "You are not in a world.");
        messages.addProperty("could_not_get_player_ref", "Could not get player reference.");
        messages.addProperty("phase_unlocked", "Phase %d unlocked! You can now get new blocks.");
        messages.addProperty("progress_phase_format", "Phase %d: %d/%d blocks | Total: %d");
        messages.addProperty("progress_hud_title", "Oneblock Progress");
        messages.addProperty("spawn_teleported", "Teleported to spawn.");
        messages.addProperty("spawn_set", "Spawn point set at your current location.");
        messages.addProperty("spawn_not_set", "Spawn point is not set. An admin must use /spawn setspawn first.");
        messages.addProperty("spawn_world_not_loaded", "Spawn world '%s' is not loaded.");
        messages.addProperty("spawn_first_join_teleported", "Welcome! You have been teleported to spawn.");
        defaultConfig.add("messages", messages);
        
        return defaultConfig;
    }

    /**
     * Returns the message string for the given key from messages section.
     * Admin-editable in messages.json under "messages". Returns key if not found.
     */
    public String getMessage(String key) {
        if (config == null || !config.has("messages")) return key;
        try {
            if (!config.getAsJsonObject("messages").has(key)) return key;
            return config.getAsJsonObject("messages").get(key).getAsString();
        } catch (Exception e) {
            return key;
        }
    }

    /**
     * Returns the message string with %s/%d placeholders replaced by the given values (in order).
     */
    public String getMessage(String key, Object... replacements) {
        String template = getMessage(key);
        if (replacements == null || replacements.length == 0) return template;
        for (Object r : replacements) {
            String val = r == null ? "null" : r.toString();
            int idx = template.indexOf("%s");
            if (idx < 0) idx = template.indexOf("%d");
            if (idx >= 0) {
                String placeholder = template.substring(idx, idx + 2);
                template = template.substring(0, idx) + val + template.substring(idx + 2);
            }
        }
        return template;
    }
    
    public int getPrefixBracketColor() {
        return parseColor(config.getAsJsonObject("prefix").get("bracketColor").getAsString());
    }
    
    public int getPrefixTextColor() {
        return parseColor(config.getAsJsonObject("prefix").get("textColor").getAsString());
    }
    
    public String getPrefixText() {
        return config.getAsJsonObject("prefix").get("text").getAsString();
    }
    
    public int getErrorColor() {
        return parseColor(config.getAsJsonObject("colors").get("error").getAsString());
    }
    
    public int getSuccessColor() {
        return parseColor(config.getAsJsonObject("colors").get("success").getAsString());
    }
    
    public int getInfoColor() {
        return parseColor(config.getAsJsonObject("colors").get("info").getAsString());
    }
    
    public int getWarningColor() {
        return parseColor(config.getAsJsonObject("colors").get("warning").getAsString());
    }
    
    public String getPrefixBracketColorHex() {
        return config.getAsJsonObject("prefix").get("bracketColor").getAsString();
    }
    
    public String getPrefixTextColorHex() {
        return config.getAsJsonObject("prefix").get("textColor").getAsString();
    }
    
    public String getErrorColorHex() {
        return config.getAsJsonObject("colors").get("error").getAsString();
    }
    
    public String getSuccessColorHex() {
        return config.getAsJsonObject("colors").get("success").getAsString();
    }
    
    public String getInfoColorHex() {
        return config.getAsJsonObject("colors").get("info").getAsString();
    }
    
    public String getWarningColorHex() {
        return config.getAsJsonObject("colors").get("warning").getAsString();
    }
    
    private int parseColor(String hex) {
        try {
            return Integer.parseInt(hex, 16);
        } catch (NumberFormatException e) {
            return 0xFFFFFF;
        }
    }
}
