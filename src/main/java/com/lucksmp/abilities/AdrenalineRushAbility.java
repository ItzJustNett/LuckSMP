package com.lucksmp.abilities;

import com.lucksmp.LuckSMP;
import com.lucksmp.books.LuckBookType;
import org.bukkit.Particle;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.UUID;

public class AdrenalineRushAbility extends BookAbility {
    private static final String EFFECT_KEY = "adrenaline_rush";

    public AdrenalineRushAbility(LuckSMP plugin) {
        super(plugin, LuckBookType.ADRENALINE_RUSH);
    }

    @EventHandler
    public void onDamage(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player player)) return;
        if (!(event.getEntity() instanceof LivingEntity)) return;
        if (!hasBook(player)) return;

        UUID uuid = player.getUniqueId();

        // If ability is already active
        if (getEffectManager().isEffectActive(uuid, EFFECT_KEY)) {
            // 30% chance for extra hit
            if (rollChance("extra-hit")) {
                int level = getEffectManager().getData(uuid, EFFECT_KEY, "level", 0);
                level++;
                getEffectManager().setData(uuid, EFFECT_KEY, "level", level);
                applyEffects(player, level);
            }
            return;
        }

        // Try to activate: 20% chance
        if (!rollChance("ability")) return;

        sendActivationMessage(player);
        getEffectManager().setData(uuid, EFFECT_KEY, "level", 0);

        // First hit: Absorption 5 + Haste 2
        applyEffects(player, 0);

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

    private void applyEffects(Player player, int extraHits) {
        // Cap absorption at level 7 (16 absorption hearts) to prevent excessive stacking
        int absorptionLevel = Math.min(4 + extraHits, 6); // Absorption 5 = amplifier 4, max 7 = amplifier 6
        int hasteLevel = Math.min(1 + extraHits, 3);      // Haste 2 = amplifier 1, max 4 = amplifier 3

        player.addPotionEffect(new PotionEffect(PotionEffectType.ABSORPTION, 900, absorptionLevel, false, true));
        player.addPotionEffect(new PotionEffect(PotionEffectType.HASTE, 900, hasteLevel, false, true));

        // Red energy particles (more intense with more stacks)
        int particleCount = 10 + (extraHits * 5);
        player.getWorld().spawnParticle(Particle.ELECTRIC_SPARK, player.getLocation().add(0, 1, 0),
                particleCount, 0.5, 0.5, 0.5, 0.1);
        player.getWorld().spawnParticle(Particle.CRIT, player.getLocation().add(0, 1, 0),
                particleCount, 0.3, 0.5, 0.3, 0.05);
    }
}
