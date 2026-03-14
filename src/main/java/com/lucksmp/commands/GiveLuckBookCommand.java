package com.lucksmp.commands;

import com.lucksmp.LuckSMP;
import com.lucksmp.books.LuckBookType;
import com.lucksmp.data.PlayerData;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

public class GiveLuckBookCommand implements CommandExecutor, TabCompleter {
    private final LuckSMP plugin;

    public GiveLuckBookCommand(LuckSMP plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (args.length < 2) {
            sender.sendMessage(plugin.getMessage("give-fail-book")
                    .replace("{books}", getBookNames()));
            return true;
        }

        Player target = Bukkit.getPlayer(args[0]);
        if (target == null) {
            sender.sendMessage(plugin.getMessage("give-fail-player"));
            return true;
        }

        LuckBookType type = LuckBookType.fromString(args[1]);
        if (type == null) {
            sender.sendMessage(plugin.getMessage("give-fail-book")
                    .replace("{books}", getBookNames()));
            return true;
        }

        PlayerData data = plugin.getPlayerDataManager().getData(target.getUniqueId());
        if (!data.hasFreeSlot()) {
            sender.sendMessage(plugin.getMessage("give-fail-slots")
                    .replace("{player}", target.getName()));
            return true;
        }

        data.addBook(type);
        plugin.getPlayerDataManager().savePlayer(target.getUniqueId());
        sender.sendMessage(plugin.getMessage("give-success")
                .replace("{book}", type.getDisplayName())
                .replace("{player}", target.getName()));
        target.sendMessage(plugin.getMessage("luck-book-received")
                .replace("{book}", type.getDisplayName()));
        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                                 @NotNull String alias, @NotNull String[] args) {
        if (args.length == 1) {
            return Bukkit.getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(name -> name.toLowerCase().startsWith(args[0].toLowerCase()))
                    .collect(Collectors.toList());
        }
        if (args.length == 2) {
            return Arrays.stream(LuckBookType.values())
                    .map(LuckBookType::name)
                    .filter(name -> name.toLowerCase().startsWith(args[1].toLowerCase()))
                    .collect(Collectors.toList());
        }
        return List.of();
    }

    private String getBookNames() {
        return Arrays.stream(LuckBookType.values())
                .map(LuckBookType::name)
                .collect(Collectors.joining(", "));
    }
}
