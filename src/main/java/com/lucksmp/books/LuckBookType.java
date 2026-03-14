package com.lucksmp.books;

public enum LuckBookType {
    REINFORCED_ARMOR("🛡 Reinforced Armor", "Protects your armor and pushes back enemies"),
    FROSTBITE("❄ Frostbite", "Freeze your enemies in escalating stages"),
    WIND_MANIPULATION("🌪 Wind Manipulation", "Control wind charges with devastating power"),
    DARK_SENSE("🔮 Dark Sense", "Harness sculk energy to sense and weaken enemies"),
    ADRENALINE_RUSH("⚡ Adrenaline Rush", "Stack power with each consecutive hit"),
    LOCKDOWN("🔒 Lockdown", "Completely disable your enemy"),
    OVERTIME("⏰ Overtime", "Cheat death with a second chance"),
    IRON_LUNG("🏛 Iron Lung", "Become an unstoppable iron fortress"),
    FORTUNE_BLESSING("✨ Fortune Blessing", "Steal loot and multiply your fortune"),
    RAW_STRENGTH("💪 Raw Strength", "Break shields and amplify damage"),
    THUNDERCHARGE("⚡ Thundercharge", "Call down lightning on your foes"),
    HEALTHY_DIET("🍎 Healthy Diet", "Gain power from the food you eat");

    private final String displayName;
    private final String description;

    LuckBookType(String displayName, String description) {
        this.displayName = displayName;
        this.description = description;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getDescription() {
        return description;
    }

    public String getConfigKey() {
        return name().toLowerCase().replace('_', '-');
    }

    public int getCustomModelData() {
        return switch (this) {
            case REINFORCED_ARMOR -> 1001;
            case FROSTBITE -> 1002;
            case WIND_MANIPULATION -> 1003;
            case DARK_SENSE -> 1004;
            case ADRENALINE_RUSH -> 1005;
            case LOCKDOWN -> 1006;
            case OVERTIME -> 1007;
            case IRON_LUNG -> 1008;
            case FORTUNE_BLESSING -> 1009;
            case RAW_STRENGTH -> 1010;
            case THUNDERCHARGE -> 1011;
            case HEALTHY_DIET -> 1012;
        };
    }

    public static LuckBookType fromString(String name) {
        for (LuckBookType type : values()) {
            if (type.name().equalsIgnoreCase(name) ||
                type.displayName.equalsIgnoreCase(name) ||
                type.getConfigKey().equalsIgnoreCase(name)) {
                return type;
            }
        }
        return null;
    }
}
