package com.lucksmp.abilities;

import com.lucksmp.LuckSMP;
import com.lucksmp.books.LuckBookType;
import org.bukkit.Particle;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public class OvertimeAbility extends BookAbility {
    private final Set<UUID> reviveCooldown = new HashSet<>();

    public OvertimeAbility(LuckSMP plugin) {
        super(plugin, LuckBookType.OVERTIME);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (!hasBook(player)) return;
        if (reviveCooldown.contains(player.getUniqueId())) return;

        // Check if this damage would kill the player
        double healthAfter = player.getHealth() - event.getFinalDamage();
        if (healthAfter > 0) return;

        // 40% chance to activate
        if (!rollChance("ability")) return;

        // Cancel the lethal damage
        event.setCancelled(true);

        UUID uuid = player.getUniqueId();
        reviveCooldown.add(uuid);
        sendActivationMessage(player);
        player.sendMessage(plugin.getMessage("overtime-revive"));

        // Restore with Absorption 10 (5 extra hearts)
        player.setHealth(player.getMaxHealth());
        player.addPotionEffect(new PotionEffect(PotionEffectType.ABSORPTION, 600, 9, false, true));

        // Resurrection particles - golden burst
        player.getWorld().spawnParticle(Particle.TOTEM_OF_UNDYING, player.getLocation().add(0, 1, 0), 100, 0.5, 1, 0.5, 0.3);
        player.getWorld().spawnParticle(Particle.END_ROD, player.getLocation().add(0, 1, 0), 50, 0.5, 1, 0.5, 0.1);
        player.getWorld().spawnParticle(Particle.EXPLOSION, player.getLocation(), 5, 0.5, 0.5, 0.5, 0);
        player.getWorld().spawnParticle(Particle.FLASH, player.getLocation().add(0, 1, 0), 3);

        // Side effects (each rolled independently)
        ThreadLocalRandom random = ThreadLocalRandom.current();

        // 40% chance: break 30% of all equipped armor durability
        if (random.nextDouble() < plugin.getConfig().getDouble("chances.overtime.armor-break", 0.40)) {
            player.sendMessage(plugin.getMessage("overtime-armor-break"));
            breakArmor(player);
            player.getWorld().spawnParticle(Particle.ITEM, player.getLocation().add(0, 1, 0), 30, 0.5, 0.5, 0.5,
                new org.bukkit.inventory.ItemStack(org.bukkit.Material.IRON_CHESTPLATE));
        }

        // 40% chance: freeze player for 3 seconds
        if (random.nextDouble() < plugin.getConfig().getDouble("chances.overtime.freeze", 0.40)) {
            player.sendMessage(plugin.getMessage("overtime-freeze"));
            player.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 60, 254, false, true));
            player.getWorld().spawnParticle(Particle.BLOCK, player.getLocation().add(0, 1, 0), 50, 0.4, 0.8, 0.4,
                org.bukkit.Material.PACKED_ICE.createBlockData());
        }

        // Remove cooldown after 5 seconds to prevent instant re-proc
        new BukkitRunnable() {
            @Override
            public void run() {
                reviveCooldown.remove(uuid);
            }
        }.runTaskLater(plugin, 100);
    }

    private void breakArmor(Player player) {
        ItemStack[] armor = player.getInventory().getArmorContents();
        for (ItemStack piece : armor) {
            if (piece == null || piece.getType().isAir()) continue;
            if (piece.getItemMeta() instanceof Damageable damageable) {
                int maxDurability = piece.getType().getMaxDurability();
                int damageAmount = (int) (maxDurability * 0.30);
                int newDamage = Math.min(maxDurability - 1, damageable.getDamage() + damageAmount);
                damageable.setDamage(newDamage);
                piece.setItemMeta(damageable);
            }
        }
        player.getInventory().setArmorContents(armor);
    }
}
