package com.lucksmp.commands;

import com.lucksmp.LuckSMP;
import com.lucksmp.books.LuckBookType;
import com.lucksmp.data.PlayerData;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.Map;

public class LuckCommand implements CommandExecutor {
    private final LuckSMP plugin;

    public LuckCommand(LuckSMP plugin) {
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
        String msg = plugin.getMessage("luck-display")
                .replace("{points}", String.valueOf(data.getLuckPoints()))
                .replace("{slots}", String.valueOf(data.getAvailableSlots()));
        player.sendMessage(msg);

        // Show active books
        Map<Integer, LuckBookType> books = data.getActiveBooks();
        if (books.isEmpty()) {
            player.sendMessage(plugin.getMessage("luck-no-books"));
        } else {
            player.sendMessage(plugin.getMessage("luck-active-header"));
            for (Map.Entry<Integer, LuckBookType> entry : books.entrySet()) {
                String bookMsg = plugin.getMessage("luck-active-book")
                        .replace("{slot}", String.valueOf(entry.getKey() + 1))
                        .replace("{book}", entry.getValue().getDisplayName())
                        .replace("{desc}", entry.getValue().getDescription());
                player.sendMessage(bookMsg);
            }
        }

        return true;
    }
}
