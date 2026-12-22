package net.tfminecraft.research.util;

import java.util.Locale;

import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import net.kyori.adventure.text.Component;

/** Item names inside messages. */
public final class ItemNames {

    private ItemNames() {}

    /** The item's own name in its own colours, or its material in plain words. */
    public static Component of(ItemStack item) {
        ItemMeta meta = item.getItemMeta();
        if (meta != null && meta.hasDisplayName()) {
            return meta.displayName();
        }
        String raw = item.getType().name().toLowerCase(Locale.ROOT).replace('_', ' ');
        return Component.text(Character.toUpperCase(raw.charAt(0)) + raw.substring(1));
    }
}
