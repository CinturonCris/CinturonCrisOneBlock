package org.CinturonCris.plugin.economy;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.codecs.array.ArrayCodec;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class MoneyStorage {

    public static final BuilderCodec<MoneyStorage> CODEC =
            BuilderCodec.<MoneyStorage>builder(
                            MoneyStorage.class,
                            MoneyStorage::new
                    )
                    .append(
                            new KeyedCodec<>("Entries",
                                    new ArrayCodec<>(BalanceEntry.CODEC, BalanceEntry[]::new)
                            ),
                            (storage, entries, extraInfo) -> storage.setEntries(entries),
                            (storage, extraInfo) -> storage.getEntries()
                    )
                    .add()
                    .build();

    private Map<UUID, Long> balances;

    public MoneyStorage() {
        this.balances = new HashMap<>();
    }

    public BalanceEntry[] getEntries() {
        if (balances == null || balances.isEmpty()) {
            return new BalanceEntry[0];
        }

        BalanceEntry[] entries = new BalanceEntry[balances.size()];
        int i = 0;

        for (Map.Entry<UUID, Long> entry : balances.entrySet()) {
            entries[i++] = new BalanceEntry(entry.getKey(), entry.getValue());
        }

        return entries;
    }

    public void setEntries(BalanceEntry[] entries) {
        this.balances = new HashMap<>();

        if (entries != null) {
            for (BalanceEntry entry : entries) {
                if (entry != null && entry.playerUUID != null) {
                    this.balances.put(entry.playerUUID, entry.balance);
                }
            }
        }
    }

    public Map<UUID, Long> getBalances() {
        return balances;
    }

    public void setBalances(Map<UUID, Long> balances) {
        this.balances = balances != null ? balances : new HashMap<>();
    }

    // ------------------------------------------------------
    // BalanceEntry
    // ------------------------------------------------------

    public static class BalanceEntry {

        public static final BuilderCodec<BalanceEntry> CODEC =
                BuilderCodec.<BalanceEntry>builder(
                                BalanceEntry.class,
                                BalanceEntry::new
                        )
                        .append(
                                new KeyedCodec<>("PlayerUUID", Codec.STRING),
                                (entry, uuidStr, extraInfo) ->
                                        entry.playerUUID = uuidStr != null && !uuidStr.isEmpty()
                                                ? UUID.fromString(uuidStr)
                                                : null,
                                (entry, extraInfo) ->
                                        entry.playerUUID != null
                                                ? entry.playerUUID.toString()
                                                : ""
                        )
                        .add()
                        .append(
                                new KeyedCodec<>("Balance", Codec.LONG),
                                (entry, balance, extraInfo) -> entry.balance = balance,
                                (entry, extraInfo) -> entry.balance
                        )
                        .add()
                        .build();

        public UUID playerUUID;
        public long balance;

        public BalanceEntry() {
            this.playerUUID = null;
            this.balance = 0L;
        }

        public BalanceEntry(UUID playerUUID, long balance) {
            this.playerUUID = playerUUID;
            this.balance = balance;
        }
    }
}
