package org.natth.octopusLobby.utils;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

/**
 * A senior-level wrapper for Material and its legacy data value.
 * Ensures compatibility across 1.8 - 1.21 in a single JAR.
 */
public class MaterialData {
    private final Material material;
    private final short data;

    public MaterialData(Material material) {
        this(material, (short) 0);
    }

    public MaterialData(Material material, int data) {
        this.material = material;
        this.data = (short) data;
    }

    public Material getMaterial() {
        return material;
    }

    public short getData() {
        return data;
    }

    /**
     * Applies this material data to an existing ItemStack safely.
     */
    public ItemStack apply(ItemStack item) {
        if (item == null) return null;
        item.setType(material);
        if (data > 0) {
            item.setDurability(data);
        }
        return item;
    }
}
