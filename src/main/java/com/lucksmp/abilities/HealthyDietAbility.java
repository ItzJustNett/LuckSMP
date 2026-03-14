package com.lucksmp.abilities;

import com.lucksmp.LuckSMP;
import com.lucksmp.books.LuckBookType;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.block.Block;
import org.bukkit.block.data.Ageable;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.Collection;
import java.util.EnumSet;
import java.util.Set;

public class HealthyDietAbility extends BookAbility {

    private static final Set<Material> CROPS = EnumSet.of(
            Material.WHEAT, Material.CARROTS, Material.POTATOES,
            Material.BEETROOTS, Material.NETHER_WART,
            Material.SWEET_BERRY_BUSH, Material.MELON, Material.PUMPKIN,
            Material.COCOA
    );

    private static final Set<Material> FOODS = EnumSet.of(
            Material.APPLE, Material.BAKED_POTATO, Material.BEETROOT,
            Material.BEETROOT_SOUP, Material.BREAD, Material.CARROT,
            Material.COOKED_BEEF, Material.COOKED_CHICKEN, Material.COOKED_COD,
            Material.COOKED_MUTTON, Material.COOKED_PORKCHOP, Material.COOKED_RABBIT,
            Material.COOKED_SALMON, Material.COOKIE, Material.DRIED_KELP,
            Material.ENCHANTED_GOLDEN_APPLE, Material.GOLDEN_APPLE, Material.GOLDEN_CARROT,
            Material.HONEY_BOTTLE, Material.MELON_SLICE, Material.MUSHROOM_STEW,
            Material.POISONOUS_POTATO, Material.POTATO, Material.PUMPKIN_PIE,
            Material.RABBIT_STEW, Material.BEEF, Material.CHICKEN,
            Material.COD, Material.MUTTON, Material.PORKCHOP, Material.RABBIT,
            Material.SALMON, Material.ROTTEN_FLESH, Material.SPIDER_EYE,
            Material.SUSPICIOUS_STEW, Material.SWEET_BERRIES, Material.TROPICAL_FISH
    );

    public HealthyDietAbility(LuckSMP plugin) {
        super(plugin, LuckBookType.HEALTHY_DIET);
    }

    // Ability: 20% on eating any food
    @EventHandler
    public void onConsume(PlayerItemConsumeEvent event) {
        Player player = event.getPlayer();
        if (!hasBook(player)) return;

        ItemStack item = event.getItem();
        if (!FOODS.contains(item.getType())) return;
        if (!rollChance("ability")) return;

        sendActivationMessage(player);

        // Healing particles
        player.getWorld().spawnParticle(Particle.HEART, player.getLocation().add(0, 2, 0), 15, 0.5, 0.5, 0.5, 0);
        player.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, player.getLocation().add(0, 1, 0), 20, 0.5, 0.5, 0.5, 0.1);
        player.getWorld().spawnParticle(Particle.ENCHANT, player.getLocation().add(0, 1, 0), 30, 0.5, 1, 0.5, 0);

        // Regen 3 for 5s + Absorption
        player.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 100, 2, false, true));
        player.addPotionEffect(new PotionEffect(PotionEffectType.ABSORPTION, 600, 1, false, true));

        // Clear all negative effects
        for (PotionEffect effect : player.getActivePotionEffects()) {
            PotionEffectType type = effect.getType();
            if (isNegativeEffect(type)) {
                player.removePotionEffect(type);
                // Cleanse particles
                player.getWorld().spawnParticle(Particle.TOTEM_OF_UNDYING, player.getLocation().add(0, 1, 0), 10, 0.3, 0.5, 0.3, 0.05);
            }
        }
    }

    // Passive: 30% on harvesting crops - double drops
    @EventHandler
    public void onBlockBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        if (!hasBook(player)) return;

        Block block = event.getBlock();
        if (!CROPS.contains(block.getType())) return;

        // Check if crop is fully grown
        if (block.getBlockData() instanceof Ageable ageable) {
            if (ageable.getAge() < ageable.getMaximumAge()) return;
        }

        if (!rollChance("passive")) return;

        event.setDropItems(false);
        Collection<ItemStack> drops = block.getDrops(player.getInventory().getItemInMainHand());
        Location loc = block.getLocation().add(0.5, 0.5, 0.5);

        // Harvest particles
        player.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, loc, 20, 0.3, 0.3, 0.3, 0.1);
        player.getWorld().spawnParticle(Particle.COMPOSTER, loc, 15, 0.3, 0.3, 0.3, 0.05);

        for (ItemStack drop : drops) {
            drop.setAmount(drop.getAmount() * 2);
            player.getWorld().dropItemNaturally(loc, drop);
        }
    }

    private boolean isNegativeEffect(PotionEffectType type) {
        return type.equals(PotionEffectType.BLINDNESS)
                || type.equals(PotionEffectType.HUNGER)
                || type.equals(PotionEffectType.MINING_FATIGUE)
                || type.equals(PotionEffectType.NAUSEA)
                || type.equals(PotionEffectType.POISON)
                || type.equals(PotionEffectType.SLOWNESS)
                || type.equals(PotionEffectType.WEAKNESS)
                || type.equals(PotionEffectType.WITHER)
                || type.equals(PotionEffectType.LEVITATION)
                || type.equals(PotionEffectType.BAD_OMEN)
                || type.equals(PotionEffectType.DARKNESS);
    }
}
