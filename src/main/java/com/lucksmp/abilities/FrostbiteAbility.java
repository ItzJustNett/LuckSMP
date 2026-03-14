package com.lucksmp.abilities;

import com.lucksmp.LuckSMP;
import com.lucksmp.books.LuckBookType;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.block.Block;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class FrostbiteAbility extends BookAbility {
    private static final String EFFECT_KEY = "frostbite";

    public FrostbiteAbility(LuckSMP plugin) {
        super(plugin, LuckBookType.FROSTBITE);
    }

    @EventHandler
    public void onDamage(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player player)) return;
        if (!(event.getEntity() instanceof LivingEntity target)) return;
        if (!hasBook(player)) return;

        UUID uuid = player.getUniqueId();

        // If ability is active, try to increment stage
        if (getEffectManager().isEffectActive(uuid, EFFECT_KEY)) {
            if (rollChance("stage-increment")) {
                int currentStage = getEffectManager().getData(uuid, EFFECT_KEY, "stage", 1);
                if (currentStage < 3) {
                    currentStage++;
                    getEffectManager().setData(uuid, EFFECT_KEY, "stage", currentStage);
                }
            }
            applyStageEffects(player, target);
            return;
        }

        // Try to activate
        if (!rollChance("ability")) return;
        activateAbility(player, target);
    }

    private void activateAbility(Player player, LivingEntity target) {
        UUID uuid = player.getUniqueId();
        sendActivationMessage(player);

        getEffectManager().setData(uuid, EFFECT_KEY, "stage", 1);
        UUID targetUuid = target.getUniqueId();
        getEffectManager().setData(uuid, EFFECT_KEY, "target", targetUuid.toString());

        applyStageEffects(player, target);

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

    private void applyStageEffects(Player player, LivingEntity target) {
        UUID uuid = player.getUniqueId();
        int stage = getEffectManager().getData(uuid, EFFECT_KEY, "stage", 1);

        switch (stage) {
            case 1 -> {
                target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 60, 0, false, true));
                target.addPotionEffect(new PotionEffect(PotionEffectType.JUMP_BOOST, 60, 128, false, true));
                // Light ice particles
                target.getWorld().spawnParticle(Particle.SNOWFLAKE, target.getLocation().add(0, 1, 0), 15, 0.4, 0.6, 0.4, 0.02);
            }
            case 2 -> {
                target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 60, 1, false, true));
                target.addPotionEffect(new PotionEffect(PotionEffectType.JUMP_BOOST, 60, 128, false, true));
                // Medium ice particles
                target.getWorld().spawnParticle(Particle.SNOWFLAKE, target.getLocation().add(0, 1, 0), 25, 0.4, 0.6, 0.4, 0.05);
                target.getWorld().spawnParticle(Particle.FALLING_DUST, target.getLocation().add(0, 1, 0), 10, 0.3, 0.5, 0.3,
                    org.bukkit.block.data.BlockData.class.cast(Material.BLUE_ICE.createBlockData()));

                // Periodic freezing damage
                new BukkitRunnable() {
                    int ticks = 0;
                    @Override
                    public void run() {
                        if (ticks >= 60 || target.isDead() ||
                                !getEffectManager().isEffectActive(uuid, EFFECT_KEY)) {
                            cancel();
                            return;
                        }
                        target.damage(4.0, player); // 2 hearts = 4 damage
                        target.setFreezeTicks(target.getMaxFreezeTicks());
                        // Damage particles
                        target.getWorld().spawnParticle(Particle.ITEM, target.getLocation().add(0, 1, 0), 10, 0.3, 0.5, 0.3,
                            new org.bukkit.inventory.ItemStack(Material.ICE));
                        ticks += 40;
                    }
                }.runTaskTimer(plugin, 20, 40);
            }
            case 3 -> {
                target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 100, 2, false, true));
                target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 100, 254, false, true));
                target.setFreezeTicks(target.getMaxFreezeTicks());
                // Heavy ice particles - full freeze
                target.getWorld().spawnParticle(Particle.SNOWFLAKE, target.getLocation().add(0, 1, 0), 50, 0.5, 1, 0.5, 0.1);
                target.getWorld().spawnParticle(Particle.BLOCK, target.getLocation().add(0, 1, 0), 30, 0.4, 0.6, 0.4,
                    Material.PACKED_ICE.createBlockData());

                // Remove nearby cobwebs temporarily
                Location loc = target.getLocation();
                List<Block> cobwebs = new ArrayList<>();
                for (int x = -3; x <= 3; x++) {
                    for (int y = -3; y <= 3; y++) {
                        for (int z = -3; z <= 3; z++) {
                            Block block = loc.getBlock().getRelative(x, y, z);
                            if (block.getType() == Material.COBWEB) {
                                cobwebs.add(block);
                                block.setType(Material.AIR);
                            }
                        }
                    }
                }
                // Restore cobwebs after 5 seconds
                if (!cobwebs.isEmpty()) {
                    new BukkitRunnable() {
                        @Override
                        public void run() {
                            for (Block b : cobwebs) {
                                b.setType(Material.COBWEB);
                            }
                        }
                    }.runTaskLater(plugin, 100);
                }
            }
        }
    }
}
