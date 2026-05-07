package com.mc.elytramerge;

import org.bukkit.NamespacedKey;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/**
 * ElytraMerge
 * Combine a chestplate with an elytra on an anvil to inherit the chestplate's
 * armor, toughness and enchantments.
 */
public class ElytraMerge extends JavaPlugin {

    private static final String[] BUNDLED_LANGUAGES = {"en"};

    @Override
    public void onEnable() {
        saveDefaultConfig();
        Lang lang = loadLang(getConfig().getString("language", "en"));
        NamespacedKey mergedKey = new NamespacedKey(this, "merged");
        getServer().getPluginManager().registerEvents(new ElytraUpgradeListener(lang, mergedKey), this);
        getLogger().info("ElytraMerge enabled - combine chestplate + elytra on anvil");
    }

    /** Export bundled language files once, then load the configured one with English fallback. */
    private Lang loadLang(String language) {
        File langDir = new File(getDataFolder(), "lang");
        if (!langDir.exists()) langDir.mkdirs();

        for (String l : BUNDLED_LANGUAGES) {
            if (!new File(langDir, l + ".yml").exists()) {
                saveResource("lang/" + l + ".yml", false);
            }
        }

        File chosen = new File(langDir, language + ".yml");
        if (!chosen.exists()) {
            getLogger().warning("Language '" + language + "' not found, falling back to en");
            chosen = new File(langDir, "en.yml");
        }

        FileConfiguration cfg = YamlConfiguration.loadConfiguration(chosen);
        InputStream en = getResource("lang/en.yml");
        if (en != null) {
            cfg.setDefaults(YamlConfiguration.loadConfiguration(
                new InputStreamReader(en, StandardCharsets.UTF_8)));
        }
        return new Lang(cfg);
    }
}
