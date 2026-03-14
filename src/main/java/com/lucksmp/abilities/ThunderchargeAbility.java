package com.lucksmp.abilities;

import com.lucksmp.LuckSMP;
import com.lucksmp.books.LuckBookType;
import org.bukkit.Particle;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.weather.WeatherChangeEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.UUID;

public class ThunderchargeAbility extends BookAbility {
    private static final String EFFECT_KEY = "thundercharge";
    private static final String PASSIVE2_KEY = "thundercharge_bow";

    public ThunderchargeAbility(LuckSMP plugin) {
        super(plugin, LuckBookType.THUNDERCHARGE);
    }

    // Ability: 20% on hitting enemy, active 35s
    @EventHandler
    public void onDamage(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player player)) return;
        if (!(event.getEntity() instanceof LivingEntity target)) return;
        if (!hasBook(player)) return;

        UUID uuid = player.getUniqueId();

        // If ability already active: 25% chance for extra hit
        if (getEffectManager().isEffectActive(uuid, EFFECT_KEY)) {
            if (rollChance("extra-hit")) {
                strikeTarget(player, target);
            }
            return;
        }

        // Try to activate: 20% chance
        if (!rollChance("ability")) return;

        sendActivationMessage(player);

        // First hit effects
        strikeTarget(player, target);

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

    private void strikeTarget(Player player, LivingEntity target) {
        // Summon lightning
        target.getWorld().strikeLightningEffect(target.getLocation());
        target.damage(4.0, player); // 2 hearts

        // Lightning particles
        target.getWorld().spawnParticle(Particle.ELECTRIC_SPARK, target.getLocation().add(0, 1, 0), 40, 0.3, 1, 0.3, 0.3);
        target.getWorld().spawnParticle(Particle.FLASH, target.getLocation().add(0, 1, 0), 2);
        target.getWorld().spawnParticle(Particle.FIREWORK, target.getLocation().add(0, 0.5, 0), 20, 0.3, 0.5, 0.3, 0.1);

        // Speed 3 to player
        player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 200, 2, false, true));
        player.getWorld().spawnParticle(Particle.SWEEP_ATTACK, player.getLocation().add(0, 0.5, 0), 5, 0.3, 0.3, 0.3, 0);

        // Slowness 2 to enemy
        target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 200, 1, false, true));
    }

    // Passive 1: 50% when rain starts - Speed 2 during rain
    @EventHandler
    public void onWeatherChange(WeatherChangeEvent event) {
        if (!event.toWeatherState()) return; // Only when rain starts

        for (Player player : event.getWorld().getPlayers()) {
            if (!hasBook(player)) continue;
            if (!rollChance("passive1")) continue;

            // Apply Speed 2 - will be refreshed if rain continues
            player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 6000, 1, false, true));

            // Remove when rain stops
            new BukkitRunnable() {
                @Override
                public void run() {
                    if (!player.isOnline() || !player.getWorld().hasStorm()) {
                        player.removePotionEffect(PotionEffectType.SPEED);
                        cancel();
                    }
                }
            }.runTaskTimer(plugin, 100, 100);
        }
    }

    // Passive 2: 25% on hitting with bow/crossbow - lightning + Speed 3 (7s)
    @EventHandler
    public void onProjectileHit(ProjectileHitEvent event) {
        if (!(event.getEntity() instanceof Arrow arrow)) return;
        if (!(arrow.getShooter() instanceof Player player)) return;
        if (event.getHitEntity() == null) return;
        if (!(event.getHitEntity() instanceof LivingEntity target)) return;
        if (!hasBook(player)) return;
        if (!rollChance("passive2")) return;

        // Lightning + Speed 3 for 7s
        target.getWorld().strikeLightningEffect(target.getLocation());
        target.damage(4.0, player); // 2 hearts

        // Lightning particles
        target.getWorld().spawnParticle(Particle.ELECTRIC_SPARK, target.getLocation().add(0, 1, 0), 40, 0.3, 1, 0.3, 0.3);
        target.getWorld().spawnParticle(Particle.FLASH, target.getLocation().add(0, 1, 0), 2);

        player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 140, 2, false, true));
        player.getWorld().spawnParticle(Particle.ELECTRIC_SPARK, player.getLocation().add(0, 1, 0), 15, 0.4, 0.5, 0.4, 0.1);
    }
}
