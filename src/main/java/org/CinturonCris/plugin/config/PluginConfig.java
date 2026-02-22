package org.CinturonCris.plugin.config;

import org.CinturonCris.plugin.util.FileUtils;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Loads plugin_config.yaml: oneblock build limit and shop items/prices.
 */
public final class PluginConfig {

    private static final int DEFAULT_BUILD_LIMIT = 100;
    private static final String CONFIG_NAME = "plugin_config.yaml";

    private static volatile PluginConfig instance;
    private final int buildLimit;
    private final List<ShopItemEntry> ingredientItems;
    private final List<ShopItemEntry> utilitiesItems;
    private final List<ShopItemEntry> foodItems;

    public PluginConfig(int buildLimit, List<ShopItemEntry> ingredientItems,
                        List<ShopItemEntry> utilitiesItems, List<ShopItemEntry> foodItems) {
        this.buildLimit = Math.max(10, Math.min(500, buildLimit));
        this.ingredientItems = ingredientItems != null ? Collections.unmodifiableList(new ArrayList<>(ingredientItems)) : Collections.emptyList();
        this.utilitiesItems = utilitiesItems != null ? Collections.unmodifiableList(new ArrayList<>(utilitiesItems)) : Collections.emptyList();
        this.foodItems = foodItems != null ? Collections.unmodifiableList(new ArrayList<>(foodItems)) : Collections.emptyList();
    }

    public static PluginConfig getInstance() {
        if (instance == null) {
            synchronized (PluginConfig.class) {
                if (instance == null) {
                    instance = load();
                }
            }
        }
        return instance;
    }

    public static void reload() {
        synchronized (PluginConfig.class) {
            instance = load();
        }
    }

    public int getBuildLimit() {
        return buildLimit;
    }

    public int getHalfBuildLimit() {
        return buildLimit / 2;
    }

    public List<ShopItemEntry> getIngredientItems() {
        return ingredientItems;
    }

    public List<ShopItemEntry> getUtilitiesItems() {
        return utilitiesItems;
    }

    public List<ShopItemEntry> getFoodItems() {
        return foodItems;
    }

    public List<ShopItemEntry> getShopItemsByTab(String tab) {
        if (tab == null) return getIngredientItems();
        switch (tab.toLowerCase()) {
            case "utilities": return getUtilitiesItems();
            case "food": return getFoodItems();
            default: return getIngredientItems();
        }
    }

    private static PluginConfig load() {
        List<ShopItemEntry> ingredient = new ArrayList<>();
        List<ShopItemEntry> utilities = new ArrayList<>();
        List<ShopItemEntry> food = new ArrayList<>();

        int[] outBuildLimit = new int[]{ DEFAULT_BUILD_LIMIT };
        File dataDir = new File(FileUtils.MAIN_PATH + File.separator + "data");
        if (!dataDir.exists()) dataDir.mkdirs();
        File dataFile = new File(dataDir, CONFIG_NAME);
        if (!dataFile.exists()) {
            try (var in = PluginConfig.class.getResourceAsStream("/" + CONFIG_NAME)) {
                if (in != null) {
                    Files.copy(in, dataFile.toPath());
                }
            } catch (Exception ignored) {}
        }
        if (dataFile.exists()) {
            try (BufferedReader r = Files.newBufferedReader(dataFile.toPath(), StandardCharsets.UTF_8)) {
                parseConfig(r, outBuildLimit, ingredient, utilities, food);
            } catch (Exception e) {
                // use defaults
            }
        }
        if (ingredient.isEmpty() && utilities.isEmpty() && food.isEmpty()) {
            try (BufferedReader r = new BufferedReader(new InputStreamReader(
                    PluginConfig.class.getResourceAsStream("/" + CONFIG_NAME), StandardCharsets.UTF_8))) {
                parseConfig(r, outBuildLimit, ingredient, utilities, food);
            } catch (Exception ignored) {
            }
        }
        if (ingredient.isEmpty() && utilities.isEmpty() && food.isEmpty()) {
            addDefaultShopItems(ingredient, utilities, food);
        }
        return new PluginConfig(outBuildLimit[0], ingredient, utilities, food);
    }

    private static void parseConfig(BufferedReader r, int[] outBuildLimit,
                                    List<ShopItemEntry> ingredient, List<ShopItemEntry> utilities, List<ShopItemEntry> food) throws Exception {
        String line;
        boolean inOneblock = false;
        boolean inShopItems = false;
        int idxIng = 0, idxUtil = 0, idxFood = 0;
        while ((line = r.readLine()) != null) {
            String trimmed = line.trim();
            if (trimmed.startsWith("#") || trimmed.isEmpty()) continue;
            if (trimmed.equalsIgnoreCase("oneblock:")) {
                inOneblock = true;
                inShopItems = false;
                continue;
            }
            if (trimmed.equalsIgnoreCase("shopItems:")) {
                inOneblock = false;
                inShopItems = true;
                continue;
            }
            if (inOneblock && trimmed.toLowerCase().startsWith("buildlimit:")) {
                String num = trimmed.replaceFirst("(?i)buildlimit\\s*:\\s*", "").trim();
                try {
                    outBuildLimit[0] = Math.max(10, Math.min(500, Integer.parseInt(num)));
                } catch (NumberFormatException ignored) {}
                continue;
            }
            if (inShopItems && trimmed.startsWith("- ")) {
                String value = trimmed.substring(2).trim();
                if (value.startsWith("\"") && value.endsWith("\"")) value = value.substring(1, value.length() - 1);
                String[] parts = value.split("\\|", -1);
                if (parts.length >= 4) {
                    String tab = parts[0].trim().toLowerCase();
                    String itemId = parts[1].trim();
                    String displayName = parts[2].trim();
                    long price;
                    try {
                        price = Math.max(0, Long.parseLong(parts[3].trim()));
                    } catch (NumberFormatException e) {
                        price = 0;
                    }
                    ShopItemEntry entry = new ShopItemEntry(itemId, displayName, price, tab.equals("utilities") ? idxUtil++ : tab.equals("food") ? idxFood++ : idxIng++);
                    if (tab.equals("utilities")) utilities.add(entry);
                    else if (tab.equals("food")) food.add(entry);
                    else ingredient.add(entry);
                }
            }
        }
    }

    private static void addDefaultShopItems(List<ShopItemEntry> ingredient, List<ShopItemEntry> utilities, List<ShopItemEntry> food) {
        ingredient.add(new ShopItemEntry("Ingredient_Leather_Light", "Light Leather", 30L, 0));
        ingredient.add(new ShopItemEntry("Ingredient_Hide_Medium", "Medium Hide", 40L, 1));
        ingredient.add(new ShopItemEntry("Ingredient_Hide_Heavy", "Heavy Hide", 50L, 2));
        ingredient.add(new ShopItemEntry("Ingredient_Hide_Storm", "Storm Hide", 40L, 3));
        ingredient.add(new ShopItemEntry("Ingredient_Hide_Soft", "Soft Hide", 10L, 4));
        ingredient.add(new ShopItemEntry("Ingredient_Hide_Dark", "Dark Hide", 60L, 5));
        ingredient.add(new ShopItemEntry("Ingredient_Hide_Prismic", "Prismic Hide", 90L, 6));
        ingredient.add(new ShopItemEntry("Ingredient_Hide_Scaled", "Scaled Hide", 60L, 7));
        ingredient.add(new ShopItemEntry("Ingredient_Voidheart", "Voidheart", 250L, 8));
        ingredient.add(new ShopItemEntry("Ingredient_Sac_Venom", "Sac Venom", 15L, 9));
        ingredient.add(new ShopItemEntry("Ingredient_Void_Essence", "Essence of the Void", 5L, 10));
        ingredient.add(new ShopItemEntry("Ingredient_Bolt_Wool", "Bolt Wool", 5L, 11));
        ingredient.add(new ShopItemEntry("Ingredient_Chitin_Sturdy", "Sturdy Chitin", 30L, 12));
        ingredient.add(new ShopItemEntry("Ingredient_Fabric_Scrap_wool", "Wool Scrap", 5L, 13));
        ingredient.add(new ShopItemEntry("Ingredient_Fire_Essence", "Essence of Fire", 5L, 14));
        ingredient.add(new ShopItemEntry("Ingredient_Ice_Essence", "Essence of Ice", 5L, 15));
        utilities.add(new ShopItemEntry("Weapon_Arrow_Crude", "Crude Arrow", 2L, 0));
        utilities.add(new ShopItemEntry("Weapon_Spellbook_Rekindle_Embers", "Grimoire: Rekindle Embers", 3000L, 1));
        utilities.add(new ShopItemEntry("PortalKey_Jungles", "Fragment: Orbis - Tal'Kesi Refuge", 2800L, 2));
        utilities.add(new ShopItemEntry("PortalKey_Henges", "Fragment: Orbis - Silent Henges", 2800L, 3));
        utilities.add(new ShopItemEntry("Plant_Crop_Mana3", "Azure Kelp", 30L, 4));
        utilities.add(new ShopItemEntry("Plant_Crop_Health3", "Blood Leaf", 30L, 5));
        food.add(new ShopItemEntry("Food_Kebab_Fruit", "Kebab Fruit", 10L, 0));
        food.add(new ShopItemEntry("Food_Kebab_Vegetable", "Vegetable Kebab", 30L, 1));
        food.add(new ShopItemEntry("Food_Egg", "Egg", 2L, 2));
        food.add(new ShopItemEntry("Food_Pie_Pumpkin", "Pumpkin Pie", 12L, 3));
    }

    public static final class ShopItemEntry {
        public final String itemId;
        public final String displayName;
        public final long price;
        public final int index;

        public ShopItemEntry(String itemId, String displayName, long price, int index) {
            this.itemId = itemId;
            this.displayName = displayName;
            this.price = price;
            this.index = index;
        }
    }
}
