package org.natth.octopusLobby.utils;

import org.bukkit.Material;

public class MaterialUtils {

    private static final boolean IS_MODERN;

    static {
        boolean modern = false;
        try {
            Material.valueOf("WHITE_DYE");
            modern = true;
        } catch (Exception ignored) {}
        IS_MODERN = modern;
    }

    public static MaterialData getMaterial(String... names) {
        for (String name : names) {
            try {
                Material mat = Material.matchMaterial(name);
                if (mat == null) {
                    try {
                        mat = Material.valueOf(name);
                    } catch (IllegalArgumentException ignored) {
                    }
                }
                if (mat != null) {
                    return new MaterialData(mat);
                }
            } catch (Exception ignored) {
            }
        }
        return new MaterialData(Material.STONE);
    }

    public static MaterialData parse(String configName) {
        if (configName == null)
            return new MaterialData(Material.STONE);
        String upper = configName.trim().toUpperCase();

        if (!IS_MODERN) {
            // Handle legacy 1.8 - 1.12 color data mapping
            switch (upper) {
                // Stained Glass Panes
                case "WHITE_STAINED_GLASS_PANE": return new MaterialData(getLegacy("STAINED_GLASS_PANE"), 0);
                case "ORANGE_STAINED_GLASS_PANE": return new MaterialData(getLegacy("STAINED_GLASS_PANE"), 1);
                case "MAGENTA_STAINED_GLASS_PANE": return new MaterialData(getLegacy("STAINED_GLASS_PANE"), 2);
                case "LIGHT_BLUE_STAINED_GLASS_PANE": return new MaterialData(getLegacy("STAINED_GLASS_PANE"), 3);
                case "YELLOW_STAINED_GLASS_PANE": return new MaterialData(getLegacy("STAINED_GLASS_PANE"), 4);
                case "LIME_STAINED_GLASS_PANE": return new MaterialData(getLegacy("STAINED_GLASS_PANE"), 5);
                case "PINK_STAINED_GLASS_PANE": return new MaterialData(getLegacy("STAINED_GLASS_PANE"), 6);
                case "GRAY_STAINED_GLASS_PANE": return new MaterialData(getLegacy("STAINED_GLASS_PANE"), 7);
                case "LIGHT_GRAY_STAINED_GLASS_PANE": return new MaterialData(getLegacy("STAINED_GLASS_PANE"), 8);
                case "CYAN_STAINED_GLASS_PANE": return new MaterialData(getLegacy("STAINED_GLASS_PANE"), 9);
                case "PURPLE_STAINED_GLASS_PANE": return new MaterialData(getLegacy("STAINED_GLASS_PANE"), 10);
                case "BLUE_STAINED_GLASS_PANE": return new MaterialData(getLegacy("STAINED_GLASS_PANE"), 11);
                case "BROWN_STAINED_GLASS_PANE": return new MaterialData(getLegacy("STAINED_GLASS_PANE"), 12);
                case "GREEN_STAINED_GLASS_PANE": return new MaterialData(getLegacy("STAINED_GLASS_PANE"), 13);
                case "RED_STAINED_GLASS_PANE": return new MaterialData(getLegacy("STAINED_GLASS_PANE"), 14);
                case "BLACK_STAINED_GLASS_PANE": return new MaterialData(getLegacy("STAINED_GLASS_PANE"), 15);

                // Dyes
                case "WHITE_DYE": return new MaterialData(getLegacy("INK_SACK"), 15);
                case "ORANGE_DYE": return new MaterialData(getLegacy("INK_SACK"), 14);
                case "MAGENTA_DYE": return new MaterialData(getLegacy("INK_SACK"), 13);
                case "LIGHT_BLUE_DYE": return new MaterialData(getLegacy("INK_SACK"), 12);
                case "YELLOW_DYE": return new MaterialData(getLegacy("INK_SACK"), 11);
                case "LIME_DYE": return new MaterialData(getLegacy("INK_SACK"), 10);
                case "PINK_DYE": return new MaterialData(getLegacy("INK_SACK"), 9);
                case "GRAY_DYE": return new MaterialData(getLegacy("INK_SACK"), 8);
                case "LIGHT_GRAY_DYE": return new MaterialData(getLegacy("INK_SACK"), 7);
                case "CYAN_DYE": return new MaterialData(getLegacy("INK_SACK"), 6);
                case "PURPLE_DYE": return new MaterialData(getLegacy("INK_SACK"), 5);
                case "BLUE_DYE": return new MaterialData(getLegacy("INK_SACK"), 4);
                case "BROWN_DYE": return new MaterialData(getLegacy("INK_SACK"), 3);
                case "GREEN_DYE": return new MaterialData(getLegacy("INK_SACK"), 2);
                case "RED_DYE": return new MaterialData(getLegacy("INK_SACK"), 1);
                case "BLACK_DYE": return new MaterialData(getLegacy("INK_SACK"), 0);

                // Wool
                case "WHITE_WOOL": return new MaterialData(getLegacy("WOOL"), 0);
                case "ORANGE_WOOL": return new MaterialData(getLegacy("WOOL"), 1);
                case "RED_WOOL": return new MaterialData(getLegacy("WOOL"), 14);
                case "LIME_WOOL": return new MaterialData(getLegacy("WOOL"), 5);
                case "GREEN_WOOL": return new MaterialData(getLegacy("WOOL"), 13);
            }
        }

        switch (upper) {
            case "PLAYER_HEAD":
            case "SKULL_ITEM":
                return getMaterial("PLAYER_HEAD", "SKULL_ITEM");
            case "POPPY":
            case "RED_ROSE":
                return getMaterial("POPPY", "RED_ROSE");
            case "SUGAR_CANE":
            case "REEDS":
                return getMaterial("SUGAR_CANE", "REEDS");
            case "SUNFLOWER":
            case "DOUBLE_PLANT":
                return getMaterial("SUNFLOWER", "DOUBLE_PLANT");
            case "CLOCK":
            case "WATCH":
                return getMaterial("CLOCK", "WATCH");
            case "FIREWORK_ROCKET":
            case "FIREWORK":
                return getMaterial("FIREWORK_ROCKET", "FIREWORK");
            case "SHIELD":
                return getMaterial("SHIELD", "IRON_SWORD");
            case "SPAWNER":
            case "MOB_SPAWNER":
                return getMaterial("SPAWNER", "MOB_SPAWNER");
            case "RED_BED":
            case "BED":
                return getMaterial("RED_BED", "BED");
            case "GRASS_BLOCK":
            case "GRASS":
                return getMaterial("GRASS_BLOCK", "GRASS");
            case "FILLED_MAP":
            case "MAP":
                return getMaterial("FILLED_MAP", "MAP");
            default:
                return getMaterial(upper);
        }
    }

    private static Material getLegacy(String name) {
        try {
            return Material.valueOf(name);
        } catch (Exception e) {
            return Material.STONE;
        }
    }
}
