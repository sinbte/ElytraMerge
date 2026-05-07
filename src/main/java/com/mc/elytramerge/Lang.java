package com.mc.elytramerge;

import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;

/**
 * Resolves player-facing text from a language configuration.
 * Missing keys fall back to the bundled English defaults.
 */
public class Lang {

    private final FileConfiguration cfg;

    public Lang(FileConfiguration cfg) {
        this.cfg = cfg;
    }

    /** Display name of the merged elytra for the given chestplate material. */
    public String displayName(Material chestplate) {
        return cfg.getString("display-names." + chestplate.name(),
            cfg.getString("display-names.default", "§fReinforced Elytra"));
    }

    /** Material name inserted into the "fused" lore line. */
    public String materialName(Material chestplate) {
        return cfg.getString("material-names." + chestplate.name(),
            cfg.getString("material-names.default", "§fUnknown"));
    }

    /** A lore line by key (fused, armor, toughness, knockback, fireproof). */
    public String lore(String key) {
        return cfg.getString("lore." + key, "");
    }
}
