package com.lucksmp.abilities;

import com.lucksmp.LuckSMP;
import com.lucksmp.books.LuckBookType;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ExperienceOrb;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

public class FortuneBlessingAbility extends BookAbility {
    private static final String EFFECT_KEY = "fortune_blessing";

    private static final Set<Material> ORES = EnumSet.of(
            Material.COAL_ORE, Material.DEEPSLATE_COAL_ORE,
            Material.IRON_ORE, Material.DEEPSLATE_IRON_ORE,
            Material.COPPER_ORE, Material.DEEPSLATE_COPPER_ORE,
            Material.GOLD_ORE, Material.DEEPSLATE_GOLD_ORE,
            Material.REDSTONE_ORE, Material.DEEPSLATE_REDSTONE_ORE,
            Material.LAPIS_ORE, Material.DEEPSLATE_LAPIS_ORE,
            Material.DIAMOND_ORE, Material.DEEPSLATE_DIAMOND_ORE,
            Material.EMERALD_ORE, Material.DEEPSLATE_EMERALD_ORE,
            Material.NETHER_GOLD_ORE, Material.NETHER_QUARTZ_ORE
    );

    private static final Map<Material, Material> SMELT_MAP = Map.ofEntries(
            Map.entry(Material.RAW_IRON, Material.IRON_INGOT),
            Map.entry(Material.RAW_GOLD, Material.GOLD_INGOT),
            Map.entry(Material.RAW_COPPER, Material.COPPER_INGOT)
    );

    public FortuneBlessingAbility(LuckSMP plugin) {
        super(plugin, LuckBookType.FORTUNE_BLESSING);
    }

    // Ability: 20% on hitting enemy, active 45s
    @EventHandler
    public void onDamage(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player player)) return;
        if (!(event.getEntity() instanceof LivingEntity)) return;
        if (!hasBook(player)) return;
        if (getEffectManager().isEffectActive(player.getUniqueId(), EFFECT_KEY)) return;
        if (!rollChance("ability")) return;

        UUID uuid = player.getUniqueId();
        sendActivationMessage(player);

        // Ring effect: periodically steal items and slow enemies
        BukkitRunnable ringTask = new BukkitRunnable() {
            int ticks = 0;
            final int maxTicks = getDuration("ability");

            @Override
            public void run() {
                Player p = plugin.getServer().getPlayer(uuid);
                if (p == null || !p.isOnline() || ticks >= maxTicks) {
                    getEffectManager().endEffect(uuid, EFFECT_KEY);
                    if (p != null) sendExpirationMessage(p);
                    cancel();
                    return;
                }

                // Spawn golden ring particles around player
                Location loc = p.getLocation();
                for (int i = 0; i < 20; i++) {
                    double angle = 2 * Math.PI * i / 20;
                    double x = loc.getX() + 5 * Math.cos(angle);
                    double z = loc.getZ() + 5 * Math.sin(angle);
                    p.getWorld().spawnParticle(Particle.ENCHANT, x, loc.getY() + 1, z, 3, 0.2, 0.5, 0.2, 0);
                }

                // Apply effects to enemies in radius 5
                for (Entity entity : p.getNearbyEntities(5, 5, 5)) {
                    if (entity instanceof Player target && target != p) {
                        target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 40, 4, false, true));

                        // Try to steal a random combat item
                        if (ticks % 60 == 0) {
                            stealItem(p, target);
                        }
                    }
                }
                ticks += 20;
            }
        };
        getEffectManager().startEffect(uuid, EFFECT_KEY, ringTask.runTaskTimer(plugin, 0, 20));
    }

    private void stealItem(Player thief, Player victim) {
        List<Integer> combatSlots = new ArrayList<>();
        for (int i = 0; i < 9; i++) {
            ItemStack item = victim.getInventory().getItem(i);
            if (item != null && !item.getType().isAir() && isCombatItem(item)) {
                combatSlots.add(i);
            }
        }
        if (combatSlots.isEmpty()) return;

        int slot = combatSlots.get(ThreadLocalRandom.current().nextInt(combatSlots.size()));
        ItemStack stolen = victim.getInventory().getItem(slot);
        if (stolen == null) return;

        ItemStack toSteal = stolen.clone();
        toSteal.setAmount(1);

        if (stolen.getAmount() > 1) {
            stolen.setAmount(stolen.getAmount() - 1);
        } else {
            victim.getInventory().setItem(slot, null);
        }

        Map<Integer, ItemStack> leftover = thief.getInventory().addItem(toSteal);
        if (!leftover.isEmpty()) {
            thief.getWorld().dropItemNaturally(thief.getLocation(), leftover.values().iterator().next());
        }

        // Particle effect when stealing
        victim.getWorld().spawnParticle(Particle.ENCHANT, victim.getLocation().add(0, 1, 0), 30, 0.5, 0.5, 0.5, 0.1);
    }

    private boolean isCombatItem(ItemStack item) {
        return item.getType() == Material.GOLDEN_APPLE
                || item.getType() == Material.ENCHANTED_GOLDEN_APPLE
                || item.getType() == Material.EXPERIENCE_BOTTLE
                || item.getType() == Material.COBWEB
                || item.getType() == Material.WIND_CHARGE;
    }

    // Passive 1: 30% on mining ore - auto-smelt + double drops
    @EventHandler
    public void onBlockBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        if (!hasBook(player)) return;
        if (!ORES.contains(event.getBlock().getType())) return;
        if (!rollChance("passive1")) return;

        // Don't apply if using silk touch (prevents duplication exploit)
        ItemStack tool = player.getInventory().getItemInMainHand();
        if (tool.getEnchantments().containsKey(org.bukkit.enchantments.Enchantment.SILK_TOUCH)) {
            return;
        }

        event.setDropItems(false);
        Collection<ItemStack> drops = event.getBlock().getDrops(tool);
        Location loc = event.getBlock().getLocation().add(0.5, 0.5, 0.5);

        for (ItemStack drop : drops) {
            // Auto-smelt
            Material smelted = SMELT_MAP.get(drop.getType());
            if (smelted != null) {
                drop.setType(smelted);
            }
            // Double
            drop.setAmount(drop.getAmount() * 2);
            player.getWorld().dropItemNaturally(loc, drop);
        }

        // Sparkle particles on ore break
        player.getWorld().spawnParticle(Particle.FIREWORK, loc, 15, 0.3, 0.3, 0.3, 0.05);
    }

    // Passive 2: 30% on item pickup - double XP
    @EventHandler
    public void onItemPickup(EntityPickupItemEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (!hasBook(player)) return;
        if (!rollChance("passive2")) return;

        // Grant bonus XP
        int xpAmount = 5 + ThreadLocalRandom.current().nextInt(10);
        player.getWorld().spawn(player.getLocation(), ExperienceOrb.class,
                orb -> orb.setExperience(xpAmount));

        // XP particles
        player.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, player.getLocation().add(0, 1, 0), 10, 0.3, 0.3, 0.3, 0);
    }

    // Passive 3: 25% on trading with villager - Hero of the Village
    // Note: Handled in a separate villager trade listener
    // Using InventoryClickEvent with merchant inventory type
    @EventHandler
    public void onVillagerTrade(org.bukkit.event.inventory.InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (event.getInventory().getType() != org.bukkit.event.inventory.InventoryType.MERCHANT) return;
        if (event.getSlot() != 2) return; // Result slot
        if (event.getCurrentItem() == null || event.getCurrentItem().getType().isAir()) return;
        if (!hasBook(player)) return;
        if (!rollChance("passive3")) return;

        player.addPotionEffect(new PotionEffect(PotionEffectType.HERO_OF_THE_VILLAGE, 1200, 9, false, true));
    }
}
