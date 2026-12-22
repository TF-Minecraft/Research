package net.tfminecraft.research.util;

import java.util.ArrayList;
import java.util.List;

import org.bukkit.ChatColor;

import net.tfminecraft.tlibs.feedback.Arg;
import net.tfminecraft.tlibs.objects.api.subapi.StringFormatter;
import net.tfminecraft.research.Texts;

/**
 * Names and lore of aspects in the station menu. An aspect keeps the look its own file gives it until it is
 * confirmed or rejected; those two looks and every other menu text are in {@code messages.yml}.
 */
public final class GuiText {

    private GuiText() {}

    public static String format(String template) {
        return StringFormatter.formatHex(template != null ? template : "");
    }

    public static List<String> formatLoreLines(List<String> lines) {
        if (lines == null || lines.isEmpty()) {
            return List.of();
        }
        List<String> out = new ArrayList<>(lines.size());
        for (String line : lines) {
            out.add(format(line));
        }
        return out;
    }

    public static String aspectName(AspectNameStyle style, String rawName) {
        String coloured = format(rawName);
        Arg plain = Arg.text("aspect", ChatColor.stripColor(coloured));
        return switch (style) {
            case CONFIRMED -> Texts.item("aspect.name_confirmed", plain);
            case HIDDEN -> Texts.item("aspect.name_rejected", plain);
            case PLAIN -> coloured;
        };
    }

    public enum AspectNameStyle {
        CONFIRMED,
        HIDDEN,
        PLAIN
    }
}
