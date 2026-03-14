package com.lucksmp;

import com.lucksmp.abilities.*;
import com.lucksmp.books.LuckBookItem;
import com.lucksmp.commands.*;
import com.lucksmp.data.EffectManager;
import com.lucksmp.data.PlayerDataManager;
import com.lucksmp.gui.BadLuckGUI;
import com.lucksmp.gui.LuckBooksGUI;
import com.lucksmp.listeners.LuckBookInteractListener;
import com.lucksmp.listeners.PlayerListener;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;

public class LuckSMP extends JavaPlugin {

    private PlayerDataManager playerDataManager;
    private EffectManager effectManager;
    private YamlConfiguration messagesConfig;
    private LuckBooksGUI luckBooksGUI;
    private BadLuckGUI badLuckGUI;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        saveResource("messages.yml", false);
        loadMessages();

        LuckBookItem.init(this);

        effectManager = new EffectManager();
        playerDataManager = new PlayerDataManager(this);
        luckBooksGUI = new LuckBooksGUI(this);
        badLuckGUI = new BadLuckGUI(this);

        registerCommands();
        registerListeners();
        registerAbilities();

        getLogger().info("LuckSMP Enabled!");
    }

    @Override
    public void onDisable() {
        playerDataManager.saveAll();
        getLogger().info("LuckSMP Disabled!");
    }

    private void loadMessages() {
        File messagesFile = new File(getDataFolder(), "messages.yml");
        messagesConfig = YamlConfiguration.loadConfiguration(messagesFile);
    }

    public String getMessage(String key) {
        String prefix = messagesConfig.getString("prefix", "&6[LuckSMP] ");
        String msg = messagesConfig.getString(key, "&cMissing message: " + key);
        return colorize(prefix + msg);
    }

    public String getRawMessage(String key) {
        return colorize(messagesConfig.getString(key, "&cMissing message: " + key));
    }

    public static String colorize(String text) {
        return LegacyComponentSerializer.legacySection().serialize(
                LegacyComponentSerializer.legacyAmpersand().deserialize(text)
        );
    }

    private void registerCommands() {
        getCommand("luck").setExecutor(new LuckCommand(this));
        getCommand("badluck").setExecutor(new BadLuckCommand(this));
        getCommand("luckbooks").setExecutor(new LuckBooksCommand(this));
        GiveLuckBookCommand giveLuckBookCmd = new GiveLuckBookCommand(this);
        getCommand("giveluckbook").setExecutor(giveLuckBookCmd);
        getCommand("giveluckbook").setTabCompleter(giveLuckBookCmd);
    }

    private void registerListeners() {
        registerListener(new PlayerListener(this));
        registerListener(new LuckBookInteractListener(this));
        registerListener(luckBooksGUI);
        registerListener(badLuckGUI);
    }

    private void registerAbilities() {
        registerListener(new ReinforcedArmorAbility(this));
        registerListener(new FrostbiteAbility(this));
        registerListener(new WindManipulationAbility(this));
        registerListener(new DarkSenseAbility(this));
        registerListener(new AdrenalineRushAbility(this));
        registerListener(new LockdownAbility(this));
        registerListener(new OvertimeAbility(this));
        registerListener(new IronLungAbility(this));
        registerListener(new FortuneBlessingAbility(this));
        registerListener(new RawStrengthAbility(this));
        registerListener(new ThunderchargeAbility(this));
        registerListener(new HealthyDietAbility(this));
    }

    private void registerListener(Listener listener) {
        getServer().getPluginManager().registerEvents(listener, this);
    }

    public PlayerDataManager getPlayerDataManager() {
        return playerDataManager;
    }

    public EffectManager getEffectManager() {
        return effectManager;
    }

    public LuckBooksGUI getLuckBooksGUI() {
        return luckBooksGUI;
    }

    public BadLuckGUI getBadLuckGUI() {
        return badLuckGUI;
    }
}
