package org.natth.octopusLobby.utils;

import org.bukkit.ChatColor;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ColorUtils {

    private static final Pattern HEX_PATTERN_1 = Pattern.compile("&#([A-Fa-f0-9]{6})");
    private static final Pattern HEX_PATTERN_2 = Pattern.compile("<#([A-Fa-f0-9]{6})>");

    public static String color(String text) {
        if (text == null)
            return null;

        String version = org.bukkit.Bukkit.getServer().getClass().getPackage().getName();
        boolean supportsHex = !version.contains("1_8_") && !version.contains("1_9_") && !version.contains("1_10_")
                && !version.contains("1_11_") && !version.contains("1_12_") && !version.contains("1_13_")
                && !version.contains("1_14_") && !version.contains("1_15_");

        if (supportsHex) {
            Matcher match1 = HEX_PATTERN_1.matcher(text);
            while (match1.find()) {
                String color = match1.group(1);
                StringBuilder builder = new StringBuilder("§x");
                for (char c : color.toCharArray()) {
                    builder.append('§').append(c);
                }
                text = text.replace("&#" + color, builder.toString());
            }

            Matcher match2 = HEX_PATTERN_2.matcher(text);
            while (match2.find()) {
                String color = match2.group(1);
                StringBuilder builder = new StringBuilder("§x");
                for (char c : color.toCharArray()) {
                    builder.append('§').append(c);
                }
                text = text.replace("<#" + color + ">", builder.toString());
            }
        } else {
            // Strip hex tags completely if running on a server before 1.16
            Matcher match1 = HEX_PATTERN_1.matcher(text);
            while (match1.find()) {
                text = text.replace("&#" + match1.group(1), "");
            }
            Matcher match2 = HEX_PATTERN_2.matcher(text);
            while (match2.find()) {
                text = text.replace("<#" + match2.group(1) + ">", "");
            }
        }

        return ChatColor.translateAlternateColorCodes('&', text);
    }
}
