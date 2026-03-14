package com.lucksmp.listeners;

import com.lucksmp.LuckSMP;
import com.lucksmp.books.LuckBookItem;
import com.lucksmp.books.LuckBookType;
import com.lucksmp.data.PlayerData;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import java.util.concurrent.ThreadLocalRandom;

public class LuckBookInteractListener implements Listener {
    private final LuckSMP plugin;

    public LuckBookInteractListener(LuckSMP plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        if (event.getHand() != EquipmentSlot.HAND) return;

        Player player = event.getPlayer();
        ItemStack item = player.getInventory().getItemInMainHand();

        // Check for GUI item (nether star)
        if (LuckBookItem.isGUIItem(item)) {
            event.setCancelled(true);
            plugin.getLuckBooksGUI().open(player);
            return;
        }

        // Check for generic luck book
        if (LuckBookItem.isGenericLuckBook(item)) {
            event.setCancelled(true);

            PlayerData data = plugin.getPlayerDataManager().getData(player.getUniqueId());
            if (!data.hasFreeSlot()) {
                player.sendActionBar(Component.text("No available luck slots!")
                        .color(NamedTextColor.RED));
                return;
            }

            // Consume one book
            if (item.getAmount() > 1) {
                item.setAmount(item.getAmount() - 1);
            } else {
                player.getInventory().setItemInMainHand(null);
            }

            // Random book from 12 types
            LuckBookType[] types = LuckBookType.values();
            LuckBookType chosen = types[ThreadLocalRandom.current().nextInt(types.length)];

            data.addBook(chosen);
            plugin.getPlayerDataManager().savePlayer(player.getUniqueId());
            player.sendMessage(plugin.getMessage("luck-book-received")
                    .replace("{book}", chosen.getDisplayName()));
        }
    }
}
