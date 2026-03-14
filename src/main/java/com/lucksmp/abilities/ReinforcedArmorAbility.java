package com.lucksmp.abilities;

import com.lucksmp.LuckSMP;
import com.lucksmp.books.LuckBookType;
import org.bukkit.Particle;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.player.PlayerItemDamageEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import java.util.UUID;

public class ReinforcedArmorAbility extends BookAbility {

    public ReinforcedArmorAbility(LuckSMP plugin) {
        super(plugin, LuckBookType.REINFORCED_ARMOR);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onItemDamage(PlayerItemDamageEvent event) {
        Player player = event.getPlayer();
        if (!hasBook(player)) return;

        ItemStack item = event.getItem();
        if (!isArmor(item)) return;

        // Passive: 65% chance to negate armor durability on each hit
        if (rollChance("passive")) {
            event.setCancelled(true);
            return;
        }

        // Check if active effect is running (no durability mode)
        if (getEffectManager().isEffectActive(player.getUniqueId(), getEffectId())) {
            event.setCancelled(true);
            return;
        }

        // Ability: check if armor is about to break
        if (item.getItemMeta() instanceof Damageable damageable) {
            int currentDamage = damageable.getDamage();
            int maxDurability = item.getType().getMaxDurability();
            int newDamage = currentDamage + event.getDamage();

            if (newDamage >= maxDurability && rollChance("ability")) {
                event.setCancelled(true);
                activateAbility(player, item);
            }
        }
    }

    private void activateAbility(Player player, ItemStack armorPiece) {
        UUID uuid = player.getUniqueId();
        sendActivationMessage(player);

        // Heal armor by 35% durability
        if (armorPiece.getItemMeta() instanceof Damageable damageable) {
            int maxDurability = armorPiece.getType().getMaxDurability();
            int healAmount = (int) (maxDurability * 0.35);
            int newDamage = Math.max(0, damageable.getDamage() - healAmount);
            damageable.setDamage(newDamage);
            armorPiece.setItemMeta(damageable);
        }

        // Armor repair particles
        player.getWorld().spawnParticle(Particle.TOTEM_OF_UNDYING, player.getLocation().add(0, 1, 0), 30, 0.5, 0.5, 0.5, 0.1);
        player.getWorld().spawnParticle(Particle.ENCHANTED_HIT, player.getLocation().add(0, 1, 0), 20, 0.3, 0.5, 0.3, 0);

        // Push back nearby enemies
        for (Entity entity : player.getNearbyEntities(5, 5, 5)) {
            if (entity instanceof LivingEntity living && entity != player) {
                Vector direction = entity.getLocation().toVector()
                        .subtract(player.getLocation().toVector()).normalize();
                living.setVelocity(direction.multiply(1.5).setY(0.4));
                // Knockback particles
                living.getWorld().spawnParticle(Particle.EXPLOSION, living.getLocation(), 1);
            }
        }

        // Shield burst effect
        for (int i = 0; i < 20; i++) {
            double angle = 2 * Math.PI * i / 20;
            double x = player.getLocation().getX() + 2 * Math.cos(angle);
            double z = player.getLocation().getZ() + 2 * Math.sin(angle);
            player.getWorld().spawnParticle(Particle.FIREWORK, x, player.getLocation().getY() + 1, z, 1, 0, 0, 0, 0.02);
        }

        // Active 2 minutes: no armor durability
        int duration = getDuration("ability");
        BukkitRunnable task = new BukkitRunnable() {
            @Override
            public void run() {
                getEffectManager().endEffect(uuid, getEffectId());
                Player p = plugin.getServer().getPlayer(uuid);
                if (p != null) sendExpirationMessage(p);
            }
        };
        getEffectManager().startEffect(uuid, getEffectId(), task.runTaskLater(plugin, duration));
    }

    private boolean isArmor(ItemStack item) {
        if (item == null) return false;
        String name = item.getType().name();
        return name.endsWith("_HELMET") || name.endsWith("_CHESTPLATE")
                || name.endsWith("_LEGGINGS") || name.endsWith("_BOOTS");
    }
}
