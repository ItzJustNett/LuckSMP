package com.lucksmp.data;

import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class EffectManager {
    private final Map<UUID, Map<String, BukkitTask>> tasks = new ConcurrentHashMap<>();
    private final Map<UUID, Map<String, Map<String, Object>>> effectData = new ConcurrentHashMap<>();

    public void startEffect(UUID player, String effectId, BukkitTask task) {
        endEffect(player, effectId);
        tasks.computeIfAbsent(player, k -> new ConcurrentHashMap<>()).put(effectId, task);
        effectData.computeIfAbsent(player, k -> new ConcurrentHashMap<>()).put(effectId, new ConcurrentHashMap<>());
    }

    public boolean isEffectActive(UUID player, String effectId) {
        Map<String, BukkitTask> playerTasks = tasks.get(player);
        return playerTasks != null && playerTasks.containsKey(effectId);
    }

    public void setData(UUID player, String effectId, String key, Object value) {
        effectData.computeIfAbsent(player, k -> new ConcurrentHashMap<>())
                  .computeIfAbsent(effectId, k -> new ConcurrentHashMap<>())
                  .put(key, value);
    }

    @SuppressWarnings("unchecked")
    public <T> T getData(UUID player, String effectId, String key, T defaultValue) {
        Map<String, Map<String, Object>> playerData = effectData.get(player);
        if (playerData == null) return defaultValue;
        Map<String, Object> effect = playerData.get(effectId);
        if (effect == null) return defaultValue;
        Object value = effect.get(key);
        if (value == null) return defaultValue;
        return (T) value;
    }

    public void endEffect(UUID player, String effectId) {
        Map<String, BukkitTask> playerTasks = tasks.get(player);
        if (playerTasks != null) {
            BukkitTask task = playerTasks.remove(effectId);
            if (task != null) task.cancel();
            if (playerTasks.isEmpty()) tasks.remove(player);
        }
        Map<String, Map<String, Object>> playerData = effectData.get(player);
        if (playerData != null) {
            playerData.remove(effectId);
            if (playerData.isEmpty()) effectData.remove(player);
        }
    }

    public void clearAll(UUID player) {
        Map<String, BukkitTask> playerTasks = tasks.remove(player);
        if (playerTasks != null) {
            playerTasks.values().forEach(BukkitTask::cancel);
        }
        effectData.remove(player);
    }
}
