package com.lucksmp.abilities;

import com.lucksmp.LuckSMP;
import com.lucksmp.books.LuckBookType;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public class LockdownAbility extends BookAbility {
    private static final String EFFECT_KEY = "lockdown";
    private final Set<UUID> lockedPlayers = new HashSet<>();
    private final Set<UUID> windChargeLocked = new HashSet<>();

    public LockdownAbility(LuckSMP plugin) {
        super(plugin, LuckBookType.LOCKDOWN);
    }

    @EventHandler
    public void onDamage(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player player)) return;
        if (!(event.getEntity() instanceof Player target)) return;
        if (!hasBook(player)) return;

        // 2% chance to activate
        if (!rollChance("ability")) return;

        sendActivationMessage(player);
        UUID targetUuid = target.getUniqueId();

        // Lockdown activation particles - chains and cages
        target.getWorld().spawnParticle(Particle.BLOCK, target.getLocation().add(0, 1, 0), 50, 0.5, 0.7, 0.5,
            Material.CHAIN.createBlockData());
        target.getWorld().spawnParticle(Particle.BLOCK, target.getLocation().add(0, 1, 0), 30, 0.4, 0.6, 0.4,
            Material.IRON_BARS.createBlockData());
        target.getWorld().spawnParticle(Particle.ENCHANT, target.getLocation().add(0, 1, 0), 40, 0.5, 1, 0.5, 0);

        // Apply Slowness 10
        target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 200, 9, false, true));

        // Shuffle hotbar 4 times
        shuffleHotbar(target);
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> shuffleHotbar(target), 10L);
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> shuffleHotbar(target), 20L);
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> shuffleHotbar(target), 30L);

        // Disable wind charges and lock inventory
        windChargeLocked.add(targetUuid);
        lockedPlayers.add(targetUuid);

        int duration = getDuration("ability");
        new BukkitRunnable() {
            @Override
            public void run() {
                windChargeLocked.remove(targetUuid);
                lockedPlayers.remove(targetUuid);
                Player t = plugin.getServer().getPlayer(targetUuid);
                if (t != null) {
                    t.removePotionEffect(PotionEffectType.SLOWNESS);
                }
            }
        }.runTaskLater(plugin, duration);
    }

    private void shuffleHotbar(Player player) {
        if (!player.isOnline()) return;

        // Shuffle particles
        player.getWorld().spawnParticle(Particle.ENCHANT, player.getLocation().add(0, 1, 0), 15, 0.5, 0.5, 0.5, 0);

        PlayerInventory inv = player.getInventory();
        ItemStack[] hotbar = new ItemStack[9];
        for (int i = 0; i < 9; i++) {
            hotbar[i] = inv.getItem(i);
        }

        // Fisher-Yates shuffle
        ThreadLocalRandom random = ThreadLocalRandom.current();
        for (int i = 8; i > 0; i--) {
            int j = random.nextInt(i + 1);
            ItemStack temp = hotbar[i];
            hotbar[i] = hotbar[j];
            hotbar[j] = temp;
        }

        for (int i = 0; i < 9; i++) {
            inv.setItem(i, hotbar[i]);
        }
    }

    // Block wind charge usage for locked players
    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        if (!windChargeLocked.contains(player.getUniqueId())) return;

        ItemStack item = player.getInventory().getItemInMainHand();
        if (item.getType() == Material.WIND_CHARGE) {
            event.setCancelled(true);
            // Blocked particles
            player.getWorld().spawnParticle(Particle.SMOKE, player.getLocation().add(0, 1, 0), 5, 0.2, 0.2, 0.2, 0.02);
        }
    }

    // Lock inventory access for locked players
    @EventHandler(priority = EventPriority.HIGH)
    public void onInventoryOpen(InventoryOpenEvent event) {
        if (!(event.getPlayer() instanceof Player player)) return;
        if (lockedPlayers.contains(player.getUniqueId())) {
            event.setCancelled(true);
        }
    }
}
