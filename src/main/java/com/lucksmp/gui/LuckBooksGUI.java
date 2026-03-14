package com.lucksmp.gui;

import com.lucksmp.LuckSMP;
import com.lucksmp.books.LuckBookItem;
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

public class LuckBooksGUI implements Listener {
    private final LuckSMP plugin;
    private final Component title;

    // Map GUI slot index -> book data slot index
    private static final int[] BOOK_GUI_SLOTS = {2, 4, 6};

    public LuckBooksGUI(LuckSMP plugin) {
        this.plugin = plugin;
        this.title = LegacyComponentSerializer.legacyAmpersand()
                .deserialize(plugin.getRawMessage("luckbooks-gui-title"));
    }

    public void open(Player player) {
        Inventory gui = Bukkit.createInventory(null, 9, title);
        PlayerData data = plugin.getPlayerDataManager().getData(player.getUniqueId());
        int availableSlots = data.getAvailableSlots();
        Map<Integer, LuckBookType> books = data.getActiveBooks();

        for (int i = 0; i < 3; i++) {
            int guiSlot = BOOK_GUI_SLOTS[i];
            if (i >= availableSlots) {
                gui.setItem(guiSlot, createLockedPane());
            } else if (books.containsKey(i)) {
                gui.setItem(guiSlot, LuckBookItem.createSpecificLuckBook(books.get(i)));
            } else {
                gui.setItem(guiSlot, createEmptyPane());
            }
        }

        ItemStack filler = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta fillerMeta = filler.getItemMeta();
        fillerMeta.displayName(Component.text(" "));
        filler.setItemMeta(fillerMeta);
        for (int i = 0; i < 9; i++) {
            if (gui.getItem(i) == null) {
                gui.setItem(i, filler);
            }
        }

        player.openInventory(gui);
    }

    private ItemStack createLockedPane() {
        ItemStack pane = new ItemStack(Material.RED_STAINED_GLASS_PANE);
        ItemMeta meta = pane.getItemMeta();
        meta.displayName(LegacyComponentSerializer.legacyAmpersand()
                .deserialize(plugin.getRawMessage("slot-locked")));
        meta.lore(List.of(LegacyComponentSerializer.legacyAmpersand()
                .deserialize(plugin.getRawMessage("slot-locked-lore"))));
        pane.setItemMeta(meta);
        return pane;
    }

    private ItemStack createEmptyPane() {
        ItemStack pane = new ItemStack(Material.LIME_STAINED_GLASS_PANE);
        ItemMeta meta = pane.getItemMeta();
        meta.displayName(LegacyComponentSerializer.legacyAmpersand()
                .deserialize(plugin.getRawMessage("slot-empty")));
        meta.lore(List.of(LegacyComponentSerializer.legacyAmpersand()
                .deserialize(plugin.getRawMessage("slot-empty-lore"))));
        pane.setItemMeta(meta);
        return pane;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (!event.getView().title().equals(title)) return;
        event.setCancelled(true);

        int slot = event.getSlot();
        ItemStack clicked = event.getCurrentItem();
        ItemStack cursor = event.getCursor();

        // Handle taking a book OUT of a slot
        if (clicked != null && clicked.getType() == Material.ENCHANTED_BOOK) {
            LuckBookType type = LuckBookItem.getBookType(clicked);
            if (type == null) return;

            // Find which data slot this GUI slot corresponds to
            int dataSlot = getDataSlotFromGUISlot(slot);
            if (dataSlot == -1) return;

            // Remove from player data
            PlayerData data = plugin.getPlayerDataManager().getData(player.getUniqueId());
            LuckBookType removed = data.removeBookFromSlot(dataSlot);
            if (removed == null) return;

            plugin.getPlayerDataManager().savePlayer(player.getUniqueId());

            // Give them a display copy they can hold
            ItemStack copy = LuckBookItem.createDisplayCopy(type);
            Map<Integer, ItemStack> leftover = player.getInventory().addItem(copy);
            if (!leftover.isEmpty()) {
                player.getWorld().dropItemNaturally(player.getLocation(), leftover.values().iterator().next());
            }

            player.sendMessage(plugin.getMessage("book-activated")
                    .replace("{book}", type.getDisplayName()));

            // Refresh the GUI
            open(player);
            return;
        }

        // Handle putting a book INTO an empty slot
        if (cursor != null && cursor.getType() == Material.ENCHANTED_BOOK) {
            // Only allow display copies to be placed
            if (!LuckBookItem.isDisplayCopy(cursor)) return;

            LuckBookType type = LuckBookItem.getBookType(cursor);
            if (type == null) return;

            // Check if clicking an empty slot
            if (clicked == null || clicked.getType() != Material.LIME_STAINED_GLASS_PANE) return;

            int dataSlot = getDataSlotFromGUISlot(slot);
            if (dataSlot == -1) return;

            PlayerData data = plugin.getPlayerDataManager().getData(player.getUniqueId());

            // Check if slot is available and empty
            if (dataSlot >= data.getAvailableSlots()) return;
            if (data.getActiveBooks().containsKey(dataSlot)) return;

            // Prevent duplicate books
            if (data.hasBook(type)) {
                player.sendActionBar(Component.text("You already have this book equipped!")
                        .color(NamedTextColor.RED));
                return;
            }

            // Add to player data
            data.getActiveBooks().put(dataSlot, type);
            plugin.getPlayerDataManager().savePlayer(player.getUniqueId());

            // Remove from cursor
            if (cursor.getAmount() > 1) {
                cursor.setAmount(cursor.getAmount() - 1);
            } else {
                player.setItemOnCursor(null);
            }

            // Refresh the GUI
            open(player);
        }
    }

    private int getDataSlotFromGUISlot(int guiSlot) {
        for (int i = 0; i < BOOK_GUI_SLOTS.length; i++) {
            if (BOOK_GUI_SLOTS[i] == guiSlot) {
                return i;
            }
        }
        return -1;
    }
}
