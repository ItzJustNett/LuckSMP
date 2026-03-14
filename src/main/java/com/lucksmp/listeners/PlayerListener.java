package com.lucksmp.listeners;

import com.lucksmp.LuckSMP;
import com.lucksmp.books.LuckBookItem;
import com.lucksmp.books.LuckBookType;
import com.lucksmp.data.PlayerData;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.List;

public class PlayerListener implements Listener {
    private final LuckSMP plugin;

    public PlayerListener(LuckSMP plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        // Ensure player data exists (creates with 0 points if new)
        plugin.getPlayerDataManager().getData(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        plugin.getEffectManager().clearAll(event.getPlayer().getUniqueId());
        plugin.getPlayerDataManager().savePlayer(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player victim = event.getEntity();
        Player killer = victim.getKiller();

        // Victim loses 1 luck point
        PlayerData victimData = plugin.getPlayerDataManager().getData(victim.getUniqueId());
        int penalty = plugin.getConfig().getInt("luck.death-penalty", 1);
        victimData.removeLuckPoints(penalty);

        // Handle books in slots that are now locked
        List<LuckBookType> lostBooks = victimData.removeOverflowBooks();
        for (LuckBookType bookType : lostBooks) {
            // Drop the book as a display copy at death location
            victim.getWorld().dropItemNaturally(
                    victim.getLocation(),
                    LuckBookItem.createDisplayCopy(bookType)
            );
        }

        victim.sendMessage(plugin.getMessage("death-luck-lost")
                .replace("{points}", String.valueOf(victimData.getLuckPoints())));
        plugin.getPlayerDataManager().savePlayer(victim.getUniqueId());

        // Killer gets a generic luck book drop
        if (killer != null && killer != victim) {
            killer.getWorld().dropItemNaturally(
                    victim.getLocation(),
                    LuckBookItem.createGenericLuckBook()
            );
        }
    }
}
