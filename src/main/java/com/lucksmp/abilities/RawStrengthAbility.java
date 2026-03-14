package com.lucksmp.abilities;

import com.lucksmp.LuckSMP;
import com.lucksmp.books.LuckBookType;
import org.bukkit.Particle;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class RawStrengthAbility extends BookAbility {
    private static final String EFFECT_KEY = "raw_strength";
    private final Set<UUID> shieldDisabledTargets = new HashSet<>();

    public RawStrengthAbility(LuckSMP plugin) {
        super(plugin, LuckBookType.RAW_STRENGTH);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDamage(EntityDamageByEntityEvent event) {
        if (event.isCancelled()) return;
        if (!(event.getDamager() instanceof Player player)) return;
        if (!(event.getEntity() instanceof Player target)) return;
        if (!hasBook(player)) return;

        UUID uuid = player.getUniqueId();

        // Check if ability is active
        if (getEffectManager().isEffectActive(uuid, EFFECT_KEY)) {
            int hits = getEffectManager().getData(uuid, EFFECT_KEY, "hits", 0);
            hits++;
            getEffectManager().setData(uuid, EFFECT_KEY, "hits", hits);

            if (hits <= 3) {
                // Disable target's shield longer
                target.setCooldown(org.bukkit.Material.SHIELD, 100 + (hits * 100)); // 5s + 5s per hit
                target.getWorld().spawnParticle(Particle.ITEM, target.getLocation().add(0, 1, 0), 15, 0.3, 0.5, 0.3,
                    new org.bukkit.inventory.ItemStack(org.bukkit.Material.SHIELD));
            } else {
                // After 3 hits: 1.4x damage
                event.setDamage(event.getDamage() * 1.4);
                player.getWorld().spawnParticle(Particle.CRIT, target.getLocation().add(0, 1, 0), 20, 0.3, 0.5, 0.3, 0.1);
                player.getWorld().spawnParticle(Particle.SWEEP_ATTACK, player.getLocation().add(0, 1, 0), 3, 0.3, 0.3, 0.3, 0);
            }
            return;
        }

        // Ability trigger: 40% on disabling enemy shield
        // Detect shield disable: player used axe and target was blocking
        ItemStack weapon = player.getInventory().getItemInMainHand();
        if (!weapon.getType().name().endsWith("_AXE")) return;
        if (!target.isBlocking()) return;
        if (!rollChance("ability")) return;

        sendActivationMessage(player);
        getEffectManager().setData(uuid, EFFECT_KEY, "hits", 0);

        // Strength activation particles
        player.getWorld().spawnParticle(Particle.ANGRY_VILLAGER, player.getLocation().add(0, 2, 0), 10, 0.5, 0.5, 0.5, 0);
        player.getWorld().spawnParticle(Particle.CRIT, player.getLocation().add(0, 1, 0), 30, 0.5, 0.5, 0.5, 0.2);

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

    // Passive: 15% on drinking a Strength potion - double duration
    @EventHandler
    public void onConsume(PlayerItemConsumeEvent event) {
        Player player = event.getPlayer();
        if (!hasBook(player)) return;

        ItemStack item = event.getItem();
        if (!(item.getItemMeta() instanceof PotionMeta potionMeta)) return;

        boolean hasStrength = false;
        for (PotionEffect effect : potionMeta.getCustomEffects()) {
            if (effect.getType().equals(PotionEffectType.STRENGTH)) {
                hasStrength = true;
                break;
            }
        }

        if (!hasStrength) {
            // Check base potion type
            if (potionMeta.getBasePotionType() != null) {
                for (PotionEffect effect : potionMeta.getBasePotionType().getPotionEffects()) {
                    if (effect.getType().equals(PotionEffectType.STRENGTH)) {
                        hasStrength = true;
                        break;
                    }
                }
            }
        }

        if (!hasStrength) return;
        if (!rollChance("passive")) return;

        // Potion boost particles
        player.getWorld().spawnParticle(Particle.ENCHANT, player.getLocation().add(0, 1, 0), 20, 0.5, 0.5, 0.5, 0.1);

        // Double strength duration after consuming
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            PotionEffect current = player.getPotionEffect(PotionEffectType.STRENGTH);
            if (current != null) {
                player.addPotionEffect(new PotionEffect(
                        PotionEffectType.STRENGTH,
                        current.getDuration() * 2,
                        current.getAmplifier(),
                        current.isAmbient(),
                        current.hasParticles()
                ));
                player.getWorld().spawnParticle(Particle.ANGRY_VILLAGER, player.getLocation().add(0, 2, 0), 5, 0.3, 0.3, 0.3, 0);
            }
        }, 1L);
    }
}
