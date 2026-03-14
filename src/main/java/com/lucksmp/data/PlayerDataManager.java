package com.lucksmp.data;

import com.lucksmp.LuckSMP;
import com.lucksmp.books.LuckBookType;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class PlayerDataManager {
    private final LuckSMP plugin;
    private final File dataFile;
    private YamlConfiguration dataConfig;
    private final Map<UUID, PlayerData> playerDataMap = new ConcurrentHashMap<>();

    public PlayerDataManager(LuckSMP plugin) {
        this.plugin = plugin;
        this.dataFile = new File(plugin.getDataFolder(), "playerdata.yml");
        loadAll();
    }

    public PlayerData getData(UUID uuid) {
        return playerDataMap.computeIfAbsent(uuid, PlayerData::new);
    }

    public void loadAll() {
        if (!dataFile.exists()) {
            dataConfig = new YamlConfiguration();
            return;
        }
        dataConfig = YamlConfiguration.loadConfiguration(dataFile);
        ConfigurationSection playersSection = dataConfig.getConfigurationSection("players");
        if (playersSection == null) return;

        for (String uuidStr : playersSection.getKeys(false)) {
            UUID uuid = UUID.fromString(uuidStr);
            ConfigurationSection pSection = playersSection.getConfigurationSection(uuidStr);
            if (pSection == null) continue;

            PlayerData data = new PlayerData(uuid);
            data.setLuckPoints(pSection.getInt("luck-points", 0));

            ConfigurationSection booksSection = pSection.getConfigurationSection("books");
            if (booksSection != null) {
                for (String slotStr : booksSection.getKeys(false)) {
                    int slot = Integer.parseInt(slotStr);
                    String bookName = booksSection.getString(slotStr);
                    LuckBookType type = LuckBookType.fromString(bookName);
                    if (type != null) {
                        data.getActiveBooks().put(slot, type);
                    }
                }
            }
            playerDataMap.put(uuid, data);
        }
    }

    public void saveAll() {
        dataConfig = new YamlConfiguration();
        for (Map.Entry<UUID, PlayerData> entry : playerDataMap.entrySet()) {
            String path = "players." + entry.getKey().toString();
            PlayerData data = entry.getValue();
            dataConfig.set(path + ".luck-points", data.getLuckPoints());

            for (Map.Entry<Integer, LuckBookType> bookEntry : data.getActiveBooks().entrySet()) {
                dataConfig.set(path + ".books." + bookEntry.getKey(), bookEntry.getValue().name());
            }
            if (data.getActiveBooks().isEmpty()) {
                dataConfig.set(path + ".books", null);
            }
        }
        try {
            dataConfig.save(dataFile);
        } catch (IOException e) {
            plugin.getLogger().severe("Failed to save player data: " + e.getMessage());
        }
    }

    public void savePlayer(UUID uuid) {
        PlayerData data = playerDataMap.get(uuid);
        if (data == null) return;

        // Load existing config if not already loaded
        if (dataConfig == null || !dataFile.exists()) {
            if (dataFile.exists()) {
                dataConfig = YamlConfiguration.loadConfiguration(dataFile);
            } else {
                dataConfig = new YamlConfiguration();
            }
        }

        String path = "players." + uuid.toString();
        dataConfig.set(path + ".luck-points", data.getLuckPoints());

        // Clear old books data first
        dataConfig.set(path + ".books", null);

        // Save active books
        for (Map.Entry<Integer, LuckBookType> bookEntry : data.getActiveBooks().entrySet()) {
            dataConfig.set(path + ".books." + bookEntry.getKey(), bookEntry.getValue().name());
        }

        try {
            dataConfig.save(dataFile);
        } catch (IOException e) {
            plugin.getLogger().severe("Failed to save player data for " + uuid + ": " + e.getMessage());
        }
    }
}
