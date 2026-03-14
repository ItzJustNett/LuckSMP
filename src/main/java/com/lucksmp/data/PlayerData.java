package com.lucksmp.data;

import com.lucksmp.books.LuckBookType;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class PlayerData {
    private final UUID uuid;
    private int luckPoints;
    private final Map<Integer, LuckBookType> activeBooks = new HashMap<>();

    public PlayerData(UUID uuid) {
        this.uuid = uuid;
        this.luckPoints = 0;
    }

    public UUID getUuid() {
        return uuid;
    }

    public int getLuckPoints() {
        return luckPoints;
    }

    public void setLuckPoints(int luckPoints) {
        this.luckPoints = luckPoints;
    }

    public void addLuckPoints(int amount) {
        this.luckPoints += amount;
    }

    public void removeLuckPoints(int amount) {
        this.luckPoints -= amount;
    }

    /**
     * Removes books from slots that are no longer available due to reduced luck points.
     * Returns a list of removed books that should be given back to the player.
     */
    public java.util.List<LuckBookType> removeOverflowBooks() {
        java.util.List<LuckBookType> removed = new java.util.ArrayList<>();
        int availableSlots = getAvailableSlots();

        // Remove books from slots that are now locked
        java.util.Iterator<java.util.Map.Entry<Integer, LuckBookType>> iterator = activeBooks.entrySet().iterator();
        while (iterator.hasNext()) {
            java.util.Map.Entry<Integer, LuckBookType> entry = iterator.next();
            if (entry.getKey() >= availableSlots) {
                removed.add(entry.getValue());
                iterator.remove();
            }
        }

        return removed;
    }

    public int getAvailableSlots() {
        if (luckPoints >= 1) return 3;
        if (luckPoints >= -1) return 2;
        if (luckPoints == -2) return 1;
        return 0;
    }

    public Map<Integer, LuckBookType> getActiveBooks() {
        return activeBooks;
    }

    public boolean hasBook(LuckBookType type) {
        return activeBooks.containsValue(type);
    }

    public boolean addBook(LuckBookType type) {
        int slots = getAvailableSlots();
        for (int i = 0; i < slots; i++) {
            if (!activeBooks.containsKey(i)) {
                activeBooks.put(i, type);
                return true;
            }
        }
        return false;
    }

    public boolean removeBook(LuckBookType type) {
        for (Map.Entry<Integer, LuckBookType> entry : activeBooks.entrySet()) {
            if (entry.getValue() == type) {
                activeBooks.remove(entry.getKey());
                return true;
            }
        }
        return false;
    }

    public LuckBookType removeBookFromSlot(int slot) {
        return activeBooks.remove(slot);
    }

    public int getFilledSlotCount() {
        return activeBooks.size();
    }

    public boolean hasFreeSlot() {
        return getFilledSlotCount() < getAvailableSlots();
    }
}
