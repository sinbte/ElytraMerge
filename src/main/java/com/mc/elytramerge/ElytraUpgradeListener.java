package com.mc.elytramerge;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.inventory.AnvilInventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.persistence.PersistentDataType;

import java.util.*;

/**
 * Elytra upgrade system.
 * Combine a chestplate with an elytra on an anvil to inherit the chestplate's
 * armor value, toughness and enchantments.
 */
public class ElytraUpgradeListener implements Listener {

    private static final Map<Material, Integer> ARMOR_VALUES = Map.of(
        Material.LEATHER_CHESTPLATE, 3,
        Material.CHAINMAIL_CHESTPLATE, 5,
        Material.IRON_CHESTPLATE, 6,
        Material.GOLDEN_CHESTPLATE, 5,
        Material.DIAMOND_CHESTPLATE, 8,
        Material.NETHERITE_CHESTPLATE, 8
    );

    private static final Map<Material, Integer> TOUGHNESS_VALUES = Map.of(
        Material.DIAMOND_CHESTPLATE, 2,
        Material.NETHERITE_CHESTPLATE, 3
    );

    private final Lang lang;
    private final NamespacedKey mergedKey;

    public ElytraUpgradeListener(Lang lang, NamespacedKey mergedKey) {
        this.lang = lang;
        this.mergedKey = mergedKey;
    }

    @EventHandler
    public void onPrepareAnvil(PrepareAnvilEvent event) {
        AnvilInventory inv = event.getInventory();
        ItemStack first = inv.getItem(0);
        ItemStack second = inv.getItem(1);

        if (first == null || second == null) return;

        // Detect elytra + chestplate (either slot order)
        ItemStack elytra = null;
        ItemStack chestplate = null;

        if (first.getType() == Material.ELYTRA && isChestplate(second.getType())) {
            elytra = first;
            chestplate = second;
        } else if (second.getType() == Material.ELYTRA && isChestplate(first.getType())) {
            elytra = second;
            chestplate = first;
        }

        if (elytra == null || chestplate == null) return;

        // Refuse elytras that have already been merged once
        ItemMeta elytraMeta = elytra.getItemMeta();
        if (elytraMeta != null && elytraMeta.getPersistentDataContainer()
                .has(mergedKey, PersistentDataType.BYTE)) {
            return;
        }

        // Build the result
        ItemStack result = elytra.clone();
        ItemMeta meta = result.getItemMeta();
        if (meta == null) return;

        Material chestType = chestplate.getType();

        // Clear the attribute modifiers we are about to add
        meta.removeAttributeModifier(Attribute.ARMOR);
        meta.removeAttributeModifier(Attribute.ARMOR_TOUGHNESS);
        meta.removeAttributeModifier(Attribute.KNOCKBACK_RESISTANCE);

        // Armor value
        int armorValue = ARMOR_VALUES.getOrDefault(chestType, 0);
        if (armorValue > 0) {
            meta.addAttributeModifier(Attribute.ARMOR,
                new AttributeModifier(UUID.randomUUID(), "elytra_armor", armorValue,
                    AttributeModifier.Operation.ADD_NUMBER, EquipmentSlot.CHEST));
        }

        // Toughness
        int toughness = TOUGHNESS_VALUES.getOrDefault(chestType, 0);
        if (toughness > 0) {
            meta.addAttributeModifier(Attribute.ARMOR_TOUGHNESS,
                new AttributeModifier(UUID.randomUUID(), "elytra_toughness", toughness,
                    AttributeModifier.Operation.ADD_NUMBER, EquipmentSlot.CHEST));
        }

        // Netherite-only perks
        if (chestType == Material.NETHERITE_CHESTPLATE) {
            // +10% knockback resistance
            meta.addAttributeModifier(Attribute.KNOCKBACK_RESISTANCE,
                new AttributeModifier(UUID.randomUUID(), "elytra_kb", 0.1,
                    AttributeModifier.Operation.ADD_NUMBER, EquipmentSlot.CHEST));
            // Fireproof
            meta.setFireResistant(true);
        }

        // Display name
        meta.setDisplayName(lang.displayName(chestType));

        // Merge enchantments
        mergeEnchantments(meta, chestplate);

        // Lore
        List<String> lore = new ArrayList<>();
        String materialName = lang.materialName(chestType);
        lore.add(lang.lore("fused").replace("%material%", materialName));
        lore.add("");
        if (armorValue > 0) lore.add(lang.lore("armor").replace("%value%", String.valueOf(armorValue)));
        if (toughness > 0) lore.add(lang.lore("toughness").replace("%value%", String.valueOf(toughness)));
        if (chestType == Material.NETHERITE_CHESTPLATE) {
            lore.add(lang.lore("knockback"));
            lore.add(lang.lore("fireproof"));
        }
        meta.setLore(lore);

        // Mark as merged so it cannot be merged again
        meta.getPersistentDataContainer().set(mergedKey, PersistentDataType.BYTE, (byte) 1);

        result.setItemMeta(meta);
        event.setResult(result);
        inv.setRepairCost(1);
    }

    private boolean isChestplate(Material type) {
        return ARMOR_VALUES.containsKey(type);
    }

    private void mergeEnchantments(ItemMeta meta, ItemStack chestplate) {
        ItemMeta chestMeta = chestplate.getItemMeta();
        if (chestMeta == null) return;

        Map<Enchantment, Integer> chestEnchants = chestMeta.getEnchants();
        Map<Enchantment, Integer> existingEnchants = new HashMap<>(meta.getEnchants());

        for (Map.Entry<Enchantment, Integer> entry : chestEnchants.entrySet()) {
            Enchantment ench = entry.getKey();
            int level = entry.getValue();

            // Skip curses
            if (ench == Enchantment.BINDING_CURSE || ench == Enchantment.VANISHING_CURSE) {
                continue;
            }

            // Combine levels when the same enchantment is already present
            if (existingEnchants.containsKey(ench)) {
                int existingLevel = existingEnchants.get(ench);
                if (level == existingLevel && level < ench.getMaxLevel()) {
                    level = existingLevel + 1;
                } else {
                    level = Math.max(level, existingLevel);
                }
            }

            meta.addEnchant(ench, level, true);
        }
    }
}
