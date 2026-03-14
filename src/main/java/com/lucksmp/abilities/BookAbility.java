package com.lucksmp.abilities;

import com.lucksmp.LuckSMP;
import com.lucksmp.books.LuckBookType;
import com.lucksmp.data.EffectManager;
import com.lucksmp.data.PlayerData;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;

import java.util.concurrent.ThreadLocalRandom;

public abstract class BookAbility implements Listener {
    protected final LuckSMP plugin;
    protected final LuckBookType bookType;

    public BookAbility(LuckSMP plugin, LuckBookType bookType) {
        this.plugin = plugin;
        this.bookType = bookType;
    }

    protected boolean hasBook(Player player) {
        return plugin.getPlayerDataManager().getData(player.getUniqueId()).hasBook(bookType);
    }

    protected boolean rollChance(String chanceKey) {
        double chance = plugin.getConfig().getDouble("chances." + bookType.getConfigKey() + "." + chanceKey, 0.5);
        return ThreadLocalRandom.current().nextDouble() < chance;
    }

    protected EffectManager getEffectManager() {
        return plugin.getEffectManager();
    }

    protected String getEffectId() {
        return bookType.name().toLowerCase();
    }

    protected int getDuration(String key) {
        return plugin.getConfig().getInt("durations." + bookType.getConfigKey() + "." + key, 600);
    }

    protected void sendActivationMessage(Player player) {
        player.sendMessage(plugin.getMessage("book-activated")
                .replace("{book}", bookType.getDisplayName()));
    }

    protected void sendExpirationMessage(Player player) {
        player.sendMessage(plugin.getMessage("book-expired")
                .replace("{book}", bookType.getDisplayName()));
    }
}
