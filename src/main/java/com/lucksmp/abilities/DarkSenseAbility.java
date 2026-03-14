package com.lucksmp.abilities;

import com.lucksmp.LuckSMP;
import com.lucksmp.books.LuckBookType;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.ArrayList;
import java.util.List;

public class DarkSenseAbility extends BookAbility {
    private static final String EFFECT_KEY = "dark_sense";

    public DarkSenseAbility(LuckSMP plugin) {
        super(plugin, LuckBookType.DARK_SENSE);
    }

    // Ability: 30% on eating (right-clicking) a Sculk Catalyst
    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        if (event.getHand() != EquipmentSlot.HAND) return;

        Player player = event.getPlayer();
        ItemStack item = player.getInventory().getItemInMainHand();
        if (item.getType() != Material.SCULK_CATALYST) return;
        if (!hasBook(player)) return;
        if (getEffectManager().isEffectActive(player.getUniqueId(), EFFECT_KEY)) return; // Cooldown check
        if (!rollChance("ability")) return;

        event.setCancelled(true);
        sendActivationMessage(player);

        // Start cooldown (30 seconds)
        BukkitRunnable cooldownTask = new BukkitRunnable() {
            @Override
            public void run() {
                getEffectManager().endEffect(player.getUniqueId(), EFFECT_KEY);
            }
        };
        getEffectManager().startEffect(player.getUniqueId(), EFFECT_KEY, cooldownTask.runTaskLater(plugin, 600));

        // Consume one sculk catalyst
        if (item.getAmount() > 1) {
            item.setAmount(item.getAmount() - 1);
        } else {
            player.getInventory().setItemInMainHand(null);
        }

        // Sonic Boom effect on nearby enemies
        for (Entity entity : player.getNearbyEntities(8, 8, 8)) {
            if (entity instanceof Player target && target != player) {
                target.damage(10.0, player);
                target.getWorld().playSound(target.getLocation(),
                        org.bukkit.Sound.ENTITY_WARDEN_SONIC_BOOM, 1.0f, 1.0f);
                // Sonic boom particles
                target.getWorld().spawnParticle(Particle.SONIC_BOOM, target.getLocation().add(0, 1, 0), 1);
                target.getWorld().spawnParticle(Particle.SCULK_SOUL, target.getLocation().add(0, 1, 0), 20, 0.5, 0.5, 0.5, 0.1);
            }
        }

        // Dark energy burst from player
        player.getWorld().spawnParticle(Particle.WARPED_SPORE, player.getLocation().add(0, 1, 0), 50, 3, 3, 3, 0.05);

        // Disable nearby Sculk Catalysts for 10 seconds
        Location loc = player.getLocation();
        List<Block> catalysts = new ArrayList<>();
        for (int x = -5; x <= 5; x++) {
            for (int y = -5; y <= 5; y++) {
                for (int z = -5; z <= 5; z++) {
                    Block block = loc.getBlock().getRelative(x, y, z);
                    if (block.getType() == Material.SCULK_CATALYST) {
                        catalysts.add(block);
                        block.setType(Material.SCULK);
                    }
                }
            }
        }
        if (!catalysts.isEmpty()) {
            new BukkitRunnable() {
                @Override
                public void run() {
                    for (Block b : catalysts) {
                        b.setType(Material.SCULK_CATALYST);
                    }
                }
            }.runTaskLater(plugin, 200);
        }
    }

    @EventHandler
    public void onDamage(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player player)) return;
        if (!(event.getEntity() instanceof LivingEntity target)) return;
        if (!hasBook(player)) return;

        // Passive 1: 30% on hit - Regen 2 to player, Blindness to nearby enemies
        if (rollChance("passive1")) {
            player.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 100, 1, false, true));
            player.getWorld().spawnParticle(Particle.HEART, player.getLocation().add(0, 2, 0), 5, 0.3, 0.3, 0.3, 0);

            for (Entity entity : player.getNearbyEntities(8, 8, 8)) {
                if (entity instanceof LivingEntity living && entity != player) {
                    living.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 100, 0, false, true));
                    living.getWorld().spawnParticle(Particle.SQUID_INK, living.getLocation().add(0, 1, 0), 15, 0.3, 0.5, 0.3, 0.02);
                }
            }
        }

        // Passive 2: 35% when enemy is on low health (≤4 hearts = ≤8 HP)
        if (target.getHealth() <= 8.0 && rollChance("passive2")) {
            target.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, 200, 0, false, true));
            target.getWorld().spawnParticle(Particle.END_ROD, target.getLocation().add(0, 1, 0), 20, 0.3, 0.5, 0.3, 0.05);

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
