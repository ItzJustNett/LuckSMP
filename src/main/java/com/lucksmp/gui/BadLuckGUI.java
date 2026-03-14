package com.lucksmp.gui;

import com.lucksmp.LuckSMP;
import com.lucksmp.books.LuckBookType;
import com.lucksmp.data.PlayerData;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

public class BadLuckGUI implements Listener {
    private final LuckSMP plugin;
    private final Component title;

    public BadLuckGUI(LuckSMP plugin) {
        this.plugin = plugin;
        this.title = LegacyComponentSerializer.legacyAmpersand()
                .deserialize(plugin.getRawMessage("badluck-gui-title"));
    }

    public void open(Player player) {
        PlayerData data = plugin.getPlayerDataManager().getData(player.getUniqueId());
        Map<Integer, LuckBookType> books = data.getActiveBooks();

        int size = Math.max(9, ((books.size() / 9) + 1) * 9);
        Inventory gui = Bukkit.createInventory(null, size, title);

        int slot = 0;
        for (Map.Entry<Integer, LuckBookType> entry : books.entrySet()) {
            LuckBookType type = entry.getValue();
            ItemStack book = new ItemStack(Material.ENCHANTED_BOOK);
            ItemMeta meta = book.getItemMeta();
            meta.displayName(Component.text(type.getDisplayName())
                    .color(NamedTextColor.LIGHT_PURPLE)
                    .decoration(TextDecoration.ITALIC, false)
                    .decoration(TextDecoration.BOLD, true));
            meta.lore(List.of(
                    Component.text(type.getDescription())
                            .color(NamedTextColor.GRAY)
                            .decoration(TextDecoration.ITALIC, false),
                    Component.empty(),
                    Component.text("Click to sacrifice")
                            .color(NamedTextColor.RED)
                            .decoration(TextDecoration.ITALIC, false)
            ));
            // Store slot index in custom model data for identification
            meta.setCustomModelData(entry.getKey());
            book.setItemMeta(meta);
            gui.setItem(slot++, book);
        }

        player.openInventory(gui);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (!event.getView().title().equals(title)) return;
        event.setCancelled(true);

        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || clicked.getType() != Material.ENCHANTED_BOOK) return;
        if (!clicked.hasItemMeta() || !clicked.getItemMeta().hasCustomModelData()) return;

        int bookSlot = clicked.getItemMeta().getCustomModelData();
        PlayerData data = plugin.getPlayerDataManager().getData(player.getUniqueId());

        LuckBookType removed = data.removeBookFromSlot(bookSlot);
        if (removed == null) return;

        double gainChance = plugin.getConfig().getDouble("badluck.gain-chance", 0.50);
        boolean gain = ThreadLocalRandom.current().nextDouble() < gainChance;

        if (data.getLuckPoints() < 0) {
            // Has bad luck - either remove bad luck or gain a point
            if (gain) {
                data.addLuckPoints(1);
                player.sendMessage(plugin.getMessage("badluck-gained-point")
                        .replace("{points}", String.valueOf(data.getLuckPoints())));
            } else {
                data.addLuckPoints(1);
                player.sendMessage(plugin.getMessage("badluck-removed-badluck")
                        .replace("{points}", String.valueOf(data.getLuckPoints())));
            }
        } else {
            // No bad luck - gain a point
            data.addLuckPoints(1);
            player.sendMessage(plugin.getMessage("badluck-no-badluck")
                    .replace("{points}", String.valueOf(data.getLuckPoints())));
        }

        plugin.getPlayerDataManager().savePlayer(player.getUniqueId());
        player.closeInventory();
    }
}
