package com.lucksmp.abilities;

import com.lucksmp.LuckSMP;
import com.lucksmp.books.LuckBookType;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.entity.Player;
import org.bukkit.entity.WindCharge;
import org.bukkit.event.EventHandler;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.block.Action;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

public class WindManipulationAbility extends BookAbility {

    public WindManipulationAbility(LuckSMP plugin) {
        super(plugin, LuckBookType.WIND_MANIPULATION);
    }

    @EventHandler
    public void onProjectileHit(ProjectileHitEvent event) {
        if (!(event.getEntity() instanceof WindCharge windCharge)) return;
        if (!(windCharge.getShooter() instanceof Player player)) return;
        if (!hasBook(player)) return;

        if (event.getHitEntity() != null && event.getHitEntity() instanceof org.bukkit.entity.LivingEntity target) {
            // Ability: 35% on hitting enemy with wind charge
            if (rollChance("ability")) {
                sendActivationMessage(player);

                // Pull enemy toward player
                Vector direction = player.getLocation().toVector()
                        .subtract(target.getLocation().toVector()).normalize();
                target.setVelocity(direction.multiply(1.8).setY(0.3));

                // Freeze target briefly to ensure pull effect works
                target.addPotionEffect(new org.bukkit.potion.PotionEffect(
                        org.bukkit.potion.PotionEffectType.SLOWNESS, 20, 10, false, false));

                // Wind trail particles from target to player
                org.bukkit.Location start = target.getLocation().add(0, 1, 0);
                org.bukkit.Location end = player.getLocation().add(0, 1, 0);
                double distance = start.distance(end);
                for (int i = 0; i < distance * 3; i++) {
                    double ratio = i / (distance * 3);
                    org.bukkit.Location particleLoc = start.clone().add(
                        end.clone().subtract(start).multiply(ratio)
                    );
                    player.getWorld().spawnParticle(Particle.CLOUD, particleLoc, 2, 0.1, 0.1, 0.1, 0.02);
                    player.getWorld().spawnParticle(Particle.GUST, particleLoc, 1, 0, 0, 0, 0);
                }

                // Deal 3 hearts damage
                target.damage(6.0, player);
            }
        }
    }

    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        if (event.getHand() != EquipmentSlot.HAND) return;

        Player player = event.getPlayer();
        ItemStack item = player.getInventory().getItemInMainHand();

        if (item.getType() != Material.WIND_CHARGE) return;
        if (!hasBook(player)) return;

        // Passive: 20% chance to keep wind charge when using it for self-boost
        // Detect self-boost: player looking downward
        if (player.getLocation().getPitch() > 60) {
            if (rollChance("passive")) {
                // Schedule item restoration after the wind charge is consumed
                plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
                    ItemStack mainHand = player.getInventory().getItemInMainHand();
                    if (mainHand.getType() == Material.WIND_CHARGE) {
                        mainHand.setAmount(mainHand.getAmount() + 1);
                    } else {
                        player.getInventory().setItemInMainHand(new ItemStack(Material.WIND_CHARGE, 1));
                    }
                }, 1L);
            }
        }
    }
}
