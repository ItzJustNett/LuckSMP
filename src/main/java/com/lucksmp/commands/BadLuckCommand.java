package com.lucksmp.commands;

import com.lucksmp.LuckSMP;
import com.lucksmp.data.PlayerData;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public class BadLuckCommand implements CommandExecutor {
    private final LuckSMP plugin;

    public BadLuckCommand(LuckSMP plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("This command can only be used by players.");
            return true;
        }

        PlayerData data = plugin.getPlayerDataManager().getData(player.getUniqueId());
        if (data.getFilledSlotCount() == 0) {
            player.sendMessage(plugin.getMessage("badluck-no-books"));
            return true;
        }

        plugin.getBadLuckGUI().open(player);
        return true;
    }
}
