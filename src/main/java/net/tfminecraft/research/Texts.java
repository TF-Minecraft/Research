package net.tfminecraft.research;

import java.util.List;

import org.bukkit.command.CommandSender;
import org.bukkit.plugin.Plugin;

import net.tfminecraft.tlibs.feedback.Arg;
import net.tfminecraft.tlibs.feedback.Message;
import net.tfminecraft.tlibs.feedback.MessageType;
import net.tfminecraft.tlibs.feedback.PluginMessages;

/**
 * Every text Research shows, from {@code messages.yml}. The file gives each sent text its type, and with it the
 * colour and the place on screen. Until {@link #load} the copy in the jar is used.
 */
public final class Texts {

    private static final PluginMessages BUNDLED = PluginMessages.bundled(Research.class);
    private static PluginMessages messages = BUNDLED;

    private Texts() {}

    public static void load(Plugin plugin) {
        messages = PluginMessages.load(plugin);
    }

    /** Reads the server's file again. A file that cannot be read keeps the texts it had. */
    public static void reload() {
        messages.reload();
    }

    /** Everything wrong with the server's file, for staff. */
    public static List<String> problems() {
        return messages.problems();
    }

    public static Message get(String key, Arg... args) {
        return messages.get(key, MessageType.INFO, args);
    }

    /** Sends a text. One that is empty or only spaces is not sent. */
    public static void send(CommandSender to, String key, Arg... args) {
        Message message = get(key, args);
        if (!message.plain().isBlank()) {
            message.send(to);
        }
    }

    /** Sends a reload problem. A blank text in the server's file must not hide it from staff. */
    public static void sendProblem(CommandSender to, String key, Arg... args) {
        Message message = get(key, args);
        (message.plain().isBlank() ? BUNDLED.get(key, MessageType.STAFF, args) : message).send(to);
    }

    /** The text with section codes, for an item name or a lore line. */
    public static String item(String key, Arg... args) {
        return get(key, args).legacy();
    }

    /** The text as lore: no line at all when it is blank. */
    public static List<String> lore(String key, Arg... args) {
        Message message = get(key, args);
        return message.isEmpty() ? List.of() : List.of(message.legacy().split("\n", -1));
    }

    /** The text for a menu title, in the colours for light backgrounds. */
    public static String title(String key) {
        return get(key).onLightBackground().legacy();
    }

    /** A button word every plugin shares, such as {@code cancel}. */
    public static String button(String id) {
        return messages.button(id).legacy();
    }
}
