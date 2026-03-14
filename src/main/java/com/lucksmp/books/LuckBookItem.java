package com.lucksmp.books;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.List;

public class LuckBookItem {
    private static NamespacedKey LUCK_BOOK_KEY;
    private static NamespacedKey LUCK_BOOK_TYPE_KEY;
    private static NamespacedKey GUI_ITEM_KEY;
    private static NamespacedKey DISPLAY_COPY_KEY;

    public static void init(Plugin plugin) {
        LUCK_BOOK_KEY = new NamespacedKey(plugin, "luck_book");
        LUCK_BOOK_TYPE_KEY = new NamespacedKey(plugin, "luck_book_type");
        GUI_ITEM_KEY = new NamespacedKey(plugin, "gui_item");
        DISPLAY_COPY_KEY = new NamespacedKey(plugin, "display_copy");
    }

    public static ItemStack createGenericLuckBook() {
        ItemStack book = new ItemStack(Material.WRITTEN_BOOK);
        ItemMeta meta = book.getItemMeta();
        meta.displayName(Component.text("\u029F\u1D1C\u1D04\u1D0B \u0299\u1D0F\u1D0F\u1D0B")
                .color(NamedTextColor.GOLD)
                .decoration(TextDecoration.ITALIC, false)
                .decoration(TextDecoration.BOLD, true));
        meta.lore(List.of(
                Component.text("Right-click to discover your fate")
                        .color(NamedTextColor.GRAY)
                        .decoration(TextDecoration.ITALIC, true)
        ));
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        pdc.set(LUCK_BOOK_KEY, PersistentDataType.BYTE, (byte) 1);
        book.setItemMeta(meta);
        return book;
    }

    public static ItemStack createSpecificLuckBook(LuckBookType type) {
        ItemStack book = new ItemStack(Material.ENCHANTED_BOOK);
        ItemMeta meta = book.getItemMeta();
        meta.displayName(Component.text(type.getDisplayName())
                .color(NamedTextColor.LIGHT_PURPLE)
                .decoration(TextDecoration.ITALIC, false)
                .decoration(TextDecoration.BOLD, true));
        meta.lore(getDetailedLore(type));
        meta.setCustomModelData(type.getCustomModelData());
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        pdc.set(LUCK_BOOK_TYPE_KEY, PersistentDataType.STRING, type.name());
        book.setItemMeta(meta);
        return book;
    }

    public static ItemStack createDisplayCopy(LuckBookType type) {
        ItemStack book = createSpecificLuckBook(type);
        ItemMeta meta = book.getItemMeta();
        meta.getPersistentDataContainer().set(DISPLAY_COPY_KEY, PersistentDataType.BYTE, (byte) 1);
        book.setItemMeta(meta);
        return book;
    }

    public static ItemStack createGUIItem() {
        ItemStack item = new ItemStack(Material.NETHER_STAR);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text("Luck Books")
                .color(NamedTextColor.GOLD)
                .decoration(TextDecoration.ITALIC, false)
                .decoration(TextDecoration.BOLD, true));
        meta.lore(List.of(
                Component.text("Right-click to view your luck books")
                        .color(NamedTextColor.GRAY)
                        .decoration(TextDecoration.ITALIC, false)
        ));
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        pdc.set(GUI_ITEM_KEY, PersistentDataType.BYTE, (byte) 1);
        item.setItemMeta(meta);
        return item;
    }

    public static boolean isGenericLuckBook(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return false;
        return item.getItemMeta().getPersistentDataContainer()
                .has(LUCK_BOOK_KEY, PersistentDataType.BYTE);
    }

    public static boolean isGUIItem(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return false;
        return item.getItemMeta().getPersistentDataContainer()
                .has(GUI_ITEM_KEY, PersistentDataType.BYTE);
    }

    public static boolean isDisplayCopy(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return false;
        return item.getItemMeta().getPersistentDataContainer()
                .has(DISPLAY_COPY_KEY, PersistentDataType.BYTE);
    }

    public static LuckBookType getBookType(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return null;
        String typeName = item.getItemMeta().getPersistentDataContainer()
                .get(LUCK_BOOK_TYPE_KEY, PersistentDataType.STRING);
        if (typeName == null) return null;
        return LuckBookType.fromString(typeName);
    }

    public static List<Component> getDetailedLore(LuckBookType type) {
        List<Component> lore = new ArrayList<>();
        lore.add(line(NamedTextColor.GRAY, type.getDescription()));
        lore.add(Component.empty());

        switch (type) {
            case REINFORCED_ARMOR -> {
                lore.add(header("\u2694 Ability (50% on armor breaking)"));
                lore.add(detail("\u2764 Heal armor by 35% durability"));
                lore.add(detail("\u27a1 Knockback nearby enemies"));
                lore.add(detail("\u23f0 2 min no armor durability loss"));
                lore.add(Component.empty());
                lore.add(header("\u267b Passive (65% per hit)"));
                lore.add(detail("\u2728 Negate armor durability that hit"));
            }
            case FROSTBITE -> {
                lore.add(header("\u2744 Ability (25% on hit, 45s)"));
                lore.add(detail("\u26a1 Escalating freeze stages:"));
                lore.add(detail("  \u2460 Slowness I + reduced jumping"));
                lore.add(detail("  \u2461 Slowness II + freezing damage"));
                lore.add(detail("  \u2462 Slowness III + full freeze"));
                lore.add(detail("\u2699 30% per hit to upgrade stage"));
            }
            case WIND_MANIPULATION -> {
                lore.add(header("\u1f32a Ability (35% on Wind Charge hit)"));
                lore.add(detail("\u27a1 Pull enemy toward you"));
                lore.add(detail("\u2764 Deal 3\u2764 damage"));
                lore.add(Component.empty());
                lore.add(header("\u267b Passive (20% on self-boost)"));
                lore.add(detail("\u2728 Keep Wind Charge after use"));
            }
            case DARK_SENSE -> {
                lore.add(header("\u1f52e Ability (30% on eating Sculk Catalyst)"));
                lore.add(detail("\u26a1 Sonic Boom nearby enemies"));
                lore.add(detail("\u26d4 Disable nearby Sculk Catalysts 10s"));
                lore.add(Component.empty());
                lore.add(header("\u267b Passive 1 (30% on hit)"));
                lore.add(detail("\u2764 Regeneration II 5s to you"));
                lore.add(detail("\u1f441 Blindness 5s to nearby enemies"));
                lore.add(Component.empty());
                lore.add(header("\u267b Passive 2 (35% enemy low HP)"));
                lore.add(detail("\u2728 Glowing on low-health enemies"));
                lore.add(detail("\u1f578 Remove nearby cobwebs 5s"));
            }
            case ADRENALINE_RUSH -> {
                lore.add(header("\u26a1 Ability (20% on hit, 45s)"));
                lore.add(detail("\u2b50 First hit: Absorption V + Haste II"));
                lore.add(detail("\u2699 30% per hit = extra stack"));
                lore.add(detail("\u2b06 Each stack increases both levels"));
            }
            case LOCKDOWN -> {
                lore.add(header("\u1f512 Ability (2% on hit, 10s)"));
                lore.add(detail("\u26d4 Slowness X on enemy"));
                lore.add(detail("\u1f500 Shuffle enemy hotbar x4"));
                lore.add(detail("\u274c Disable enemy Wind Charges"));
                lore.add(detail("\u1f6ab Lock enemy inventory access"));
            }
            case OVERTIME -> {
                lore.add(header("\u2764 Ability (40% on death)"));
                lore.add(detail("\u2728 Revive with full health"));
                lore.add(detail("\u1f49b Absorption X (extra hearts)"));
                lore.add(Component.empty());
                lore.add(header("\u26a0 Side Effects (each 40%)"));
                lore.add(detail("\u1f6e1 Break 30% armor durability"));
                lore.add(detail("\u2744 Frozen in place for 3s"));
            }
            case IRON_LUNG -> {
                lore.add(header("\u1f6e1 Ability (30% on eating Iron Ingot, 16s)"));
                lore.add(detail("\u274c Cancel all knockback"));
                lore.add(detail("\u1f6e1 Prevent shield disable"));
                lore.add(detail("\u2194 30% reflect damage back"));
                lore.add(Component.empty());
                lore.add(header("\u267b Passive (30% on fall landing >3)"));
                lore.add(detail("\u1f4a5 Shockwave: 4\u2764 to enemies (R:4)"));
                lore.add(detail("\u26d4 Slowness V 5s to hit enemies"));
            }
            case FORTUNE_BLESSING -> {
                lore.add(header("\u2728 Ability (20% on hit, 45s)"));
                lore.add(detail("\u2b55 Ring (R:5): steal enemy items"));
                lore.add(detail("\u26d4 Slowness V to enemies in ring"));
                lore.add(Component.empty());
                lore.add(header("\u267b Passive 1 (30% mining ore)"));
                lore.add(detail("\u1f525 Auto-smelt + double drops"));
                lore.add(Component.empty());
                lore.add(header("\u267b Passive 2 (30% item pickup)"));
                lore.add(detail("\u2b50 Bonus XP on pickup"));
                lore.add(Component.empty());
                lore.add(header("\u267b Passive 3 (25% trading)"));
                lore.add(detail("\u1f451 Hero of the Village X for 60s"));
            }
            case RAW_STRENGTH -> {
                lore.add(header("\u1f4aa Ability (40% on shield break, 15s)"));
                lore.add(detail("\u2b50 First 3 hits: extend shield disable"));
                lore.add(detail("\u2694 After 3 hits: 1.4x damage"));
                lore.add(Component.empty());
                lore.add(header("\u267b Passive (15% on Strength potion)"));
                lore.add(detail("\u23f0 Double Strength potion duration"));
            }
            case THUNDERCHARGE -> {
                lore.add(header("\u26a1 Ability (20% on hit, 35s)"));
                lore.add(detail("\u26a1 Lightning strike on enemy (2\u2764)"));
                lore.add(detail("\u1f3c3 Speed III to you"));
                lore.add(detail("\u26d4 Slowness II to enemy"));
                lore.add(detail("\u2699 25% per hit = extra lightning"));
                lore.add(Component.empty());
                lore.add(header("\u267b Passive 1 (50% rain starts)"));
                lore.add(detail("\u1f3c3 Speed II during rain"));
                lore.add(Component.empty());
                lore.add(header("\u267b Passive 2 (25% bow/crossbow hit)"));
                lore.add(detail("\u26a1 Lightning + Speed III for 7s"));
            }
            case HEALTHY_DIET -> {
                lore.add(header("\u1f34e Ability (20% on eating food)"));
                lore.add(detail("\u2764 Regeneration III 5s"));
                lore.add(detail("\u1f49b Absorption (extra hearts)"));
                lore.add(detail("\u2728 Clear all negative effects"));
                lore.add(Component.empty());
                lore.add(header("\u267b Passive (30% on crop harvest)"));
                lore.add(detail("\u1f33e Double all crop drops"));
            }
        }

        lore.add(Component.empty());
        lore.add(Component.text("\u2605 Luck Book")
                .color(NamedTextColor.GOLD)
                .decoration(TextDecoration.ITALIC, false)
                .decoration(TextDecoration.BOLD, true));
        return lore;
    }

    private static Component header(String text) {
        return Component.text(text)
                .color(NamedTextColor.YELLOW)
                .decoration(TextDecoration.ITALIC, false);
    }

    private static Component detail(String text) {
        return Component.text(text)
                .color(NamedTextColor.WHITE)
                .decoration(TextDecoration.ITALIC, false);
    }

    private static Component line(NamedTextColor color, String text) {
        return Component.text(text)
                .color(color)
                .decoration(TextDecoration.ITALIC, false);
    }

    public static NamespacedKey getLuckBookKey() {
        return LUCK_BOOK_KEY;
    }

    public static NamespacedKey getLuckBookTypeKey() {
        return LUCK_BOOK_TYPE_KEY;
    }

    public static NamespacedKey getGuiItemKey() {
        return GUI_ITEM_KEY;
    }
}
