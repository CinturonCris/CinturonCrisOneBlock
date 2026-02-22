package org.CinturonCris.plugin.ui;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.protocol.packets.interface_.CustomPageLifetime;
import com.hypixel.hytale.server.core.command.system.CommandManager;
import com.hypixel.hytale.server.core.console.ConsoleSender;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.entity.entities.player.pages.InteractiveCustomUIPage;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.ui.builder.UIEventBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.core.util.NotificationUtil;
import com.hypixel.hytale.protocol.packets.interface_.NotificationStyle;
import com.hypixel.hytale.server.core.Message;

import org.CinturonCris.plugin.config.PluginConfig;
import org.CinturonCris.plugin.economy.EconomyManager;
import org.CinturonCris.plugin.util.InventoryUtil;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class ComercioPage extends InteractiveCustomUIPage<ComercioPage.ComercioEventData> {

    public static final String LAYOUT_INGREDIENT = "CinturonCrisOneblock/IngredientsComercio.ui";
    public static final String LAYOUT_UTILITIES = "CinturonCrisOneblock/UtilitiesComercio.ui";
    public static final String LAYOUT_FOOD = "CinturonCrisOneblock/FoodComercio.ui";

    private final PlayerRef playerRef;
    private final Map<String, Integer> itemQuantities = new HashMap<>();
    private String activeTab = "ingredient";
    
    private String getLayoutForTab(String tab) {
        switch (tab) {
            case "ingredient":
                return LAYOUT_INGREDIENT;
            case "utilities":
                return LAYOUT_UTILITIES;
            case "food":
                return LAYOUT_FOOD;
            default:
                return LAYOUT_INGREDIENT;
        }
    }
    
    public ComercioPage(@Nonnull PlayerRef playerRef) {
        super(playerRef, CustomPageLifetime.CanDismiss, ComercioEventData.CODEC);
        this.playerRef = playerRef;
    }
    
    public static long getBalanceForPlayer(Player player) {
        if (player == null) {
            return 0L;
        }
        PlayerRef playerRef = null;
        try {
            com.hypixel.hytale.component.Ref<com.hypixel.hytale.server.core.universe.world.storage.EntityStore> ref = player.getReference();
            if (ref != null && ref.isValid()) {
                com.hypixel.hytale.component.Store<com.hypixel.hytale.server.core.universe.world.storage.EntityStore> store = ref.getStore();
                playerRef = store.getComponent(ref, PlayerRef.getComponentType());
            }
        } catch (Exception e) {
        }
        if (playerRef == null) {
            return 0L;
        }
        return EconomyManager.getInstance().getBalance(playerRef.getUuid());
    }
    
    private static List<ShopItem> toShopItems(List<PluginConfig.ShopItemEntry> entries) {
        if (entries == null) return new ArrayList<>();
        return entries.stream()
                .map(e -> new ShopItem(e.itemId, e.displayName, e.price, e.index))
                .collect(Collectors.toList());
    }

    @Override
    public void build(
            @Nonnull Ref<EntityStore> ref,
            @Nonnull UICommandBuilder cmd,
            @Nonnull UIEventBuilder evt,
            @Nonnull Store<EntityStore> store
    ) {
        Player player = store.getComponent(ref, Player.getComponentType());
        if (player == null) return;

        try {
            String layout = getLayoutForTab(activeTab);
            cmd.append(layout);

            long balance = EconomyManager.getInstance().getBalance(playerRef.getUuid());
            
            String balanceText = formatMoney(balance);
            if (balanceText != null) {
                cmd.set("#BalanceLabel.Text", balanceText);
            }
            
            updateTabVisibility(cmd);
            
            List<ShopItem> activeItems = getActiveTabItems();
            
            if (activeTab == null) {
                activeTab = "ingredient";
            }
            

            int displayIndex = 0;
            for (ShopItem item : activeItems) {
                if (item != null && item.itemId != null) {
                    String itemLabelId = "#Label" + displayIndex;
                    String itemPriceId = "#ItemPrice" + displayIndex;
                    String quantityInputId = "#QuantityInput" + displayIndex;
                    String itemButtonId = "#ItemButton" + displayIndex;
                    String quantityIncreaseId = "#QuantityIncrease" + displayIndex;
                    String quantityDecreaseId = "#QuantityDecrease" + displayIndex;
                    String itemImageId = "#ItemImage" + displayIndex;
                    
                    String quantityKey = activeTab + "_" + displayIndex;
                    if (!itemQuantities.containsKey(quantityKey)) {
                        itemQuantities.put(quantityKey, 1);
                    }
                    
                    int quantity = itemQuantities.get(quantityKey);
                    long totalPrice = item.price * quantity;
                    
                    if (item.price == 0) {
                    }
                    
                    cmd.set(itemLabelId + ".Text", item.displayName != null ? item.displayName : item.itemId);
                    String priceText = formatMoney(totalPrice);
                    if (priceText == null || priceText.isEmpty()) {
                        priceText = "$" + totalPrice;
                    }
                    cmd.set(itemPriceId + ".Text", priceText);
                    cmd.set(quantityInputId + ".Value", String.valueOf(quantity));
                    
                    displayIndex++;
                }
            }
            
            displayIndex = 0;
            for (ShopItem item : activeItems) {
                if (item != null && item.itemId != null) {
                    String buttonId = "#ItemButton" + displayIndex;
                    String quantityInputId = "#QuantityInput" + displayIndex;
                    String increaseButtonId = "#QuantityIncrease" + displayIndex;
                    String decreaseButtonId = "#QuantityDecrease" + displayIndex;

                    String quantityKey = activeTab + "_" + displayIndex;
                    
                    evt.addEventBinding(
                        com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType.Activating,
                        buttonId,
                        new com.hypixel.hytale.server.core.ui.builder.EventData()
                            .append("Action", "buy")
                            .append("ItemIndex", String.valueOf(displayIndex))
                            .append("Tab", activeTab)
                            .append("QuantityInputId", quantityInputId),
                        false
                    );
                    
                    evt.addEventBinding(
                        com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType.Activating,
                        increaseButtonId,
                        new com.hypixel.hytale.server.core.ui.builder.EventData()
                            .append("Action", "increase")
                            .append("ItemIndex", String.valueOf(displayIndex))
                            .append("Tab", activeTab)
                            .append("QuantityInputId", quantityInputId),
                        false
                    );
                    
                    evt.addEventBinding(
                        com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType.Activating,
                        decreaseButtonId,
                        new com.hypixel.hytale.server.core.ui.builder.EventData()
                            .append("Action", "decrease")
                            .append("ItemIndex", String.valueOf(displayIndex))
                            .append("Tab", activeTab)
                            .append("QuantityInputId", quantityInputId),
                        false
                    );
                    
                    evt.addEventBinding(
                        com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType.ValueChanged,
                        quantityInputId,
                        new com.hypixel.hytale.server.core.ui.builder.EventData()
                            .append("Action", "quantityChanged")
                            .append("ItemIndex", String.valueOf(displayIndex))
                            .append("Tab", activeTab)
                            .append("QuantityInputId", quantityInputId)
                            .put("@QuantityValue", quantityInputId + ".Value"),
                        false
                    );
                    
                    displayIndex++;
                }
            }
            
            evt.addEventBinding(
                com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType.Activating,
                "#TabIngredient",
                new com.hypixel.hytale.server.core.ui.builder.EventData()
                    .append("Action", "switchTab")
                    .append("TabIndex", "ingredient"),
                false
            );
            
            evt.addEventBinding(
                com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType.Activating,
                "#TabUtilities",
                new com.hypixel.hytale.server.core.ui.builder.EventData()
                    .append("Action", "switchTab")
                    .append("TabIndex", "utilities"),
                false
            );
            
            evt.addEventBinding(
                com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType.Activating,
                "#TabFood",
                new com.hypixel.hytale.server.core.ui.builder.EventData()
                    .append("Action", "switchTab")
                    .append("TabIndex", "food"),
                false
            );
            
            evt.addEventBinding(
                com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType.Activating,
                "#CloseButton",
                new com.hypixel.hytale.server.core.ui.builder.EventData()
                    .append("Action", "close"),
                false
            );
        } catch (Exception e) {
            System.err.println("Error building ComercioPage: " + e.getMessage());
            e.printStackTrace();
        }
    }

    @Override
    public void handleDataEvent(
            @Nonnull Ref<EntityStore> ref,
            @Nonnull Store<EntityStore> store,
            @Nonnull ComercioEventData data
    ) {
        Player player = store.getComponent(ref, Player.getComponentType());
        if (player == null) return;

        try {
            if ("close".equals(data.action)) {
                this.close();
                return;
            }
            
            if ("switchTab".equals(data.action)) {
                if (data.tabIndex != null && !data.tabIndex.isEmpty()) {
                    activeTab = data.tabIndex;
                    this.rebuild();
                }
                return;
            }

            if (data.itemIndex != null && !data.itemIndex.isEmpty()) {
                try {
                    int localIndex = Integer.parseInt(data.itemIndex);
                    
                    String eventTab = data.tab != null ? data.tab : activeTab;
                    if (!eventTab.equals(activeTab)) {
                        return;
                    }
                    
                    List<ShopItem> activeItems = getActiveTabItems();
                    if (localIndex >= 0 && localIndex < activeItems.size()) {
                        ShopItem item = activeItems.get(localIndex);
                        if (item != null) {     
                            String quantityKey = activeTab + "_" + localIndex;
                            
                            if ("quantityChanged".equals(data.action)) {
                                if (data.quantityValue != null && !data.quantityValue.trim().isEmpty()) {
                                    try {
                                        String valueStr = data.quantityValue.trim();
                                        int quantity = Integer.parseInt(valueStr);
                                        quantity = Math.max(1, Math.min(99, quantity));
                                        itemQuantities.put(quantityKey, quantity);
                                    } catch (NumberFormatException e) {
                                    }
                                }
                            } else if ("buy".equals(data.action)) {
                                handleBuy(player, ref, store, item, quantityKey, data);
                            } else if ("increase".equals(data.action)) {
                                handleQuantityChange(ref, store, quantityKey, 1, data);
                            } else if ("decrease".equals(data.action)) {
                                handleQuantityChange(ref, store, quantityKey, -1, data);
                            }
                        }
                    }
                } catch (NumberFormatException e) {
                } catch (Exception e) {
                    System.err.println("Error handling event: " + e.getMessage());
                }
            }
        } catch (Exception e) {
            System.err.println("Error in handleDataEvent: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void handleQuantityChange(Ref<EntityStore> ref, Store<EntityStore> store, String quantityKey, int delta, ComercioEventData data) {
        int currentQuantity = itemQuantities.getOrDefault(quantityKey, 1);
        
        int newQuantity = Math.max(1, Math.min(99, currentQuantity + delta));
        itemQuantities.put(quantityKey, newQuantity);
        
        this.rebuild();
    }
    
    private void handleBuy(Player player, Ref<EntityStore> ref, Store<EntityStore> store, ShopItem item, String quantityKey, ComercioEventData data) {
        if (player == null || item == null || item.itemId == null) {
            return;
        }
        
        try {   
            int quantity = itemQuantities.getOrDefault(quantityKey, 1);
            
            long totalPrice = item.price * quantity;
            
            long balance = EconomyManager.getInstance().getBalance(playerRef.getUuid());
            
            if (balance < totalPrice) {
                if (playerRef != null && playerRef.getPacketHandler() != null) {
                    NotificationUtil.sendNotification(
                        playerRef.getPacketHandler(),
                        Message.raw("Insufficient Funds"),
                        Message.raw("You don't have enough money. You need: " + formatMoney(totalPrice)),
                        NotificationStyle.Warning
                    );
                }
                return;
            }
            
            if (!InventoryUtil.hasInventorySpace(player, ref, store)) {
                if (playerRef != null && playerRef.getPacketHandler() != null) {
                    NotificationUtil.sendNotification(
                        playerRef.getPacketHandler(),
                        Message.raw("Inventory Full"),
                        Message.raw("You don't have space in your inventory."),
                        NotificationStyle.Warning
                    );
                }
                return;
            }
            
            if (!EconomyManager.getInstance().removeMoney(playerRef.getUuid(), totalPrice)) {
                if (playerRef != null && playerRef.getPacketHandler() != null) {
                    NotificationUtil.sendNotification(
                        playerRef.getPacketHandler(),
                        Message.raw("Error"),
                        Message.raw("Could not process payment."),
                        NotificationStyle.Warning
                    );
                }
                return;
            }
            
            String playerName = player.getDisplayName();
            if (playerName == null || playerName.isEmpty()) {
                return;
            }
            
            String command = "give " + playerName + " " + item.itemId + " --quantity=" + quantity;
            CommandManager.get().handleCommand(ConsoleSender.INSTANCE, command);
            
            if (playerRef != null && playerRef.getPacketHandler() != null) {
                NotificationUtil.sendNotification(
                    playerRef.getPacketHandler(),
                    Message.raw("Purchase Successful"),
                    Message.raw("You bought " + quantity + "x " + item.displayName + " for " + formatMoney(totalPrice)),
                    NotificationStyle.Success
                );
            }
            
            this.rebuild();
        } catch (Exception e) {
            if (playerRef != null && playerRef.getPacketHandler() != null) {
                NotificationUtil.sendNotification(
                    playerRef.getPacketHandler(),
                    Message.raw("Error"),
                    Message.raw("Error purchasing: " + (e.getMessage() != null ? e.getMessage() : "Unknown error")),
                    NotificationStyle.Warning
                );
            }
        }
    }

    private String formatMoney(long amount) {
        try {
            return "$" + String.format("%,d", amount);
        } catch (Exception e) {
            return "$" + String.valueOf(amount);
        }
    }
    
    private List<ShopItem> getActiveTabItems() {
        return toShopItems(PluginConfig.getInstance().getShopItemsByTab(activeTab));
    }
    
    
    private void updateTabVisibility(UICommandBuilder cmd) {
        boolean showIngredient = "ingredient".equals(activeTab);
        boolean showUtilities = "utilities".equals(activeTab);
        boolean showFood = "food".equals(activeTab);
        
        updateTabButtonStyle(cmd, "#TabIngredient", showIngredient);
        updateTabButtonStyle(cmd, "#TabUtilities", showUtilities);
        updateTabButtonStyle(cmd, "#TabFood", showFood);
    }
    
    private void updateTabButtonStyle(UICommandBuilder cmd, String buttonId, boolean isActive) {
        if (isActive) {
            cmd.set(buttonId + ".Background", "#3a5a7a");
        } else {
            cmd.set(buttonId + ".Background", "#2b3542");
        }
    }

    public static class ComercioEventData {
        public static final BuilderCodec<ComercioEventData> CODEC = BuilderCodec.builder(
                ComercioEventData.class, ComercioEventData::new
        )
        .append(new KeyedCodec<>("Action", Codec.STRING), 
            (e, v) -> e.action = v, 
            e -> e.action)
        .add()
        .append(new KeyedCodec<>("ItemIndex", Codec.STRING), 
            (e, v) -> e.itemIndex = v, 
            e -> e.itemIndex)
        .add()
        .append(new KeyedCodec<>("@QuantityValue", Codec.STRING), 
            (e, v) -> e.quantityValue = v, 
            e -> e.quantityValue)
        .add()
        .append(new KeyedCodec<>("TabIndex", Codec.STRING), 
            (e, v) -> e.tabIndex = v, 
            e -> e.tabIndex)
        .add()
        .append(new KeyedCodec<>("Tab", Codec.STRING), 
            (e, v) -> e.tab = v, 
            e -> e.tab)
        .add()
        .append(new KeyedCodec<>("QuantityInputId", Codec.STRING), 
            (e, v) -> e.quantityInputId = v, 
            e -> e.quantityInputId)
        .add()
        .build();

        private String action;
        private String itemIndex;
        private String quantityValue;
        private String tabIndex;
        private String tab;
        private String quantityInputId;

        public ComercioEventData() {}
    }

    private static class ShopItem {
        final String itemId;
        final String displayName;
        final long price;
        final int index;

        ShopItem(String itemId, String displayName, long price, int index) {
            this.itemId = itemId;
            this.displayName = displayName;
            this.price = price;
            this.index = index;
        }
    }

}
