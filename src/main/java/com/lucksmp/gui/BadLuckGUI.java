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
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

public class BadLuckGUI implements Listener {
    private final LuckSMP plugin;
    private final Component title;
    private final NamespacedKey slotKey;

    public BadLuckGUI(LuckSMP plugin) {
        this.plugin = plugin;
        this.title = LegacyComponentSerializer.legacyAmpersand()
                .deserialize(plugin.getRawMessage("badluck-gui-title"));
        this.slotKey = new NamespacedKey(plugin, "badluck_slot");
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
            // Keep the book's custom model data for textures
            meta.setCustomModelData(type.getCustomModelData());
            // Store slot index in PDC instead
            meta.getPersistentDataContainer().set(slotKey, PersistentDataType.INTEGER, entry.getKey());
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
        if (!clicked.hasItemMeta()) return;

        Integer bookSlot = clicked.getItemMeta().getPersistentDataContainer()
                .get(slotKey, PersistentDataType.INTEGER);
        if (bookSlot == null) return;

        PlayerData data = plugin.getPlayerDataManager().getData(player.getUniqueId());
        int maxLuck = plugin.getConfig().getInt("luck.max-points", 3);

        // Check if already at max luck (can only sacrifice if below max)
        if (data.getLuckPoints() >= maxLuck) {
            player.sendMessage(plugin.getMessage("badluck-max-luck")
                    .replace("{points}", String.valueOf(data.getLuckPoints()))
                    .replace("{max}", String.valueOf(maxLuck)));
            player.closeInventory();
            return;
        }

        LuckBookType removed = data.removeBookFromSlot(bookSlot);
        if (removed == null) return;

        double gainChance = plugin.getConfig().getDouble("badluck.gain-chance", 0.50);
        boolean shouldGain = ThreadLocalRandom.current().nextDouble() < gainChance;

        if (data.getLuckPoints() < 0) {
            // Has bad luck - random chance to gain point vs just removing bad luck
            if (shouldGain) {
                int newPoints = Math.min(data.getLuckPoints() + 2, maxLuck); // +2: remove 1 bad luck AND gain 1 point, capped at max
                data.setLuckPoints(newPoints);
                player.sendMessage(plugin.getMessage("badluck-gained-point")
                        .replace("{points}", String.valueOf(data.getLuckPoints())));
            } else {
                int newPoints = Math.min(data.getLuckPoints() + 1, maxLuck); // +1: just remove 1 bad luck, capped at max
                data.setLuckPoints(newPoints);
                player.sendMessage(plugin.getMessage("badluck-removed-badluck")
                        .replace("{points}", String.valueOf(data.getLuckPoints())));
            }
        } else {
            // No bad luck - always gain a point (up to max)
            int newPoints = Math.min(data.getLuckPoints() + 1, maxLuck);
            data.setLuckPoints(newPoints);
            player.sendMessage(plugin.getMessage("badluck-no-badluck")
                    .replace("{points}", String.valueOf(data.getLuckPoints())));
        }

        plugin.getPlayerDataManager().savePlayer(player.getUniqueId());
        player.closeInventory();
    }
}
