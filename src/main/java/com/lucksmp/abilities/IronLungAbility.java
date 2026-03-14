package com.lucksmp.abilities;

import com.lucksmp.LuckSMP;
import com.lucksmp.books.LuckBookType;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import com.destroystokyo.paper.event.entity.EntityKnockbackByEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.UUID;

public class IronLungAbility extends BookAbility {
    private static final String EFFECT_KEY = "iron_lung";

    public IronLungAbility(LuckSMP plugin) {
        super(plugin, LuckBookType.IRON_LUNG);
    }

    // Ability: 30% on eating (right-clicking) an Iron Ingot
    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        if (event.getHand() != EquipmentSlot.HAND) return;

        Player player = event.getPlayer();
        ItemStack item = player.getInventory().getItemInMainHand();
        if (item.getType() != Material.IRON_INGOT) return;
        if (!hasBook(player)) return;
        if (!rollChance("ability")) return;

        event.setCancelled(true);
        UUID uuid = player.getUniqueId();

        // Consume one iron ingot
        if (item.getAmount() > 1) {
            item.setAmount(item.getAmount() - 1);
        } else {
            player.getInventory().setItemInMainHand(null);
        }

        sendActivationMessage(player);

        // Iron fortress activation particles
        player.getWorld().spawnParticle(Particle.BLOCK, player.getLocation().add(0, 1, 0), 50, 0.5, 0.7, 0.5,
            Material.IRON_BLOCK.createBlockData());
        player.getWorld().spawnParticle(Particle.ENCHANTED_HIT, player.getLocation().add(0, 1, 0), 30, 0.5, 0.5, 0.5, 0);

        int duration = getDuration("ability");
        BukkitRunnable task = new BukkitRunnable() {
            @Override
            public void run() {
                getEffectManager().endEffect(uuid, EFFECT_KEY);
                Player p = plugin.getServer().getPlayer(uuid);
                if (p != null) sendExpirationMessage(p);
            }
        };
        getEffectManager().startEffect(uuid, EFFECT_KEY, task.runTaskLater(plugin, duration));
    }

    // Cancel knockback during active effect
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onKnockback(EntityKnockbackByEntityEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (!hasBook(player)) return;
        if (!getEffectManager().isEffectActive(player.getUniqueId(), EFFECT_KEY)) return;
        event.setCancelled(true);

        // Show resistance particles
        player.getWorld().spawnParticle(Particle.CRIT, player.getLocation().add(0, 1, 0), 5, 0.3, 0.5, 0.3, 0);
    }

    // Reflect damage during active effect
    @EventHandler(priority = EventPriority.HIGH)
    public void onDamageReceived(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (!(event.getDamager() instanceof LivingEntity attacker)) return;
        if (!hasBook(player)) return;

        if (getEffectManager().isEffectActive(player.getUniqueId(), EFFECT_KEY)) {
            // 30% chance to reflect
            if (rollChance("reflect")) {
                double damage = event.getDamage();
                // Player takes 50% less
                event.setDamage(damage * 0.5);
                // Reflect particles
                player.getWorld().spawnParticle(Particle.ENCHANTED_HIT, player.getLocation().add(0, 1, 0), 10, 0.3, 0.5, 0.3, 0);

                // Reflect full damage to attacker
                plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
                    if (!attacker.isDead()) {
                        attacker.damage(damage, player);
                        attacker.getWorld().spawnParticle(Particle.SWEEP_ATTACK, attacker.getLocation().add(0, 1, 0), 3, 0.3, 0.3, 0.3, 0);
                    }
                }, 1L);
            }
        }
    }

    // Passive: 30% on landing after fall (>3 blocks) - shockwave
    @EventHandler
    public void onFallDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (event.getCause() != EntityDamageEvent.DamageCause.FALL) return;
        if (!hasBook(player)) return;
        if (player.getFallDistance() <= 3) return;
        if (!rollChance("passive")) return;

        // Shockwave particles
        for (int i = 0; i < 30; i++) {
            double angle = 2 * Math.PI * i / 30;
            for (int r = 1; r <= 4; r++) {
                double x = player.getLocation().getX() + r * Math.cos(angle);
                double z = player.getLocation().getZ() + r * Math.sin(angle);
                player.getWorld().spawnParticle(Particle.BLOCK, x, player.getLocation().getY() + 0.1, z, 3, 0.1, 0, 0.1,
                    Material.STONE.createBlockData());
            }
        }
        player.getWorld().spawnParticle(Particle.EXPLOSION, player.getLocation(), 3, 2, 0.5, 2, 0);

        // Shockwave: deal 4 hearts to nearby enemies
        for (Entity entity : player.getNearbyEntities(4, 4, 4)) {
            if (entity instanceof LivingEntity living && entity != player) {
                living.damage(8.0, player); // 4 hearts = 8 damage
                living.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 100, 4, false, true));
                living.getWorld().spawnParticle(Particle.SWEEP_ATTACK, living.getLocation().add(0, 1, 0), 5, 0.3, 0.3, 0.3, 0);
            }
        }
    }
}
