package net.tfminecraft.research;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import net.tfminecraft.tlibs.feedback.Arg;
import net.tfminecraft.tlibs.feedback.Channel;
import net.tfminecraft.tlibs.feedback.MessageType;
import net.tfminecraft.tlibs.feedback.SentMessages;

class TextsTest {
    private static final Pattern KEY = Pattern.compile("\"([a-z_]+\\.[a-z_]+)\"");
    private static final Set<String> SETTINGS = Set.of("text", "subtitle", "type", "theme", "prefix", "channel", "sound");
    private static final Set<String> ACTION_BAR = Set.of("station.character_required", "station.in_use",
            "station.hold_start_item", "station.missing_start_item");

    /** The messages.yml that Main, Tutorial and Dev ran before this version. */
    private static final Path OLD_FILE = Path.of("src/test/resources/messages-1.5.0-live.yml");

    @TempDir Path folder;
    private ResearchTestState state;
    private final Player player = mock(Player.class);

    @BeforeEach void setup() throws Exception { state = new ResearchTestState(); }
    @AfterEach void teardown() throws Exception { state.close(); }

    private void load(String live) throws IOException {
        Files.writeString(folder.resolve("messages.yml"), live);
        Plugin plugin = mock(Plugin.class);
        when(plugin.getName()).thenReturn("Research");
        when(plugin.getLogger()).thenReturn(Logger.getAnonymousLogger());
        when(plugin.getDataFolder()).thenReturn(folder.toFile());
        when(plugin.getResource(anyString())).thenAnswer(call -> getClass().getResourceAsStream("/" + call.getArgument(0)));
        Texts.load(plugin);
    }

    @Test void everyKeyInCodeExistsAndEveryKeyInTheFileIsUsed() throws IOException {
        Set<String> used = new TreeSet<>();
        Set<String> sent = new TreeSet<>();
        try (Stream<Path> files = Files.walk(Path.of("src/main/java"))) {
            for (Path file : files.filter(path -> path.toString().endsWith(".java")).toList()) {
                for (String line : Files.readAllLines(file)) {
                    if (!line.contains("Texts.") && !line.contains("scrapStation(")) continue;
                    Matcher key = KEY.matcher(line);
                    while (key.find()) {
                        used.add(key.group(1));
                        if (line.contains("Texts.send") || line.contains("scrapStation(")) sent.add(key.group(1));
                    }
                }
            }
        }
        YamlConfiguration yaml = shipped();
        assertEquals(keys(yaml), used);
        for (String key : sent) assertNotNull(yaml.getString(key + ".type"), key + " has no type");
    }

    @Test void noTextIsNamedLikeASetting() {
        YamlConfiguration yaml = shipped();
        for (String key : yaml.getKeys(true)) {
            ConfigurationSection section = yaml.getConfigurationSection(key);
            if (section != null && !section.isSet("text")) {
                assertTrue(Collections.disjoint(SETTINGS, section.getKeys(false)), key);
            }
        }
    }

    @Test void onlySimpleRefusalsUseTheActionBarAndNothingPlaysASoundOrNamesThePlugin() throws IOException {
        load("");
        YamlConfiguration yaml = shipped();
        for (String key : keys(yaml)) {
            assertEquals(Set.of(ACTION_BAR.contains(key) ? Channel.ACTION_BAR : Channel.CHAT), Texts.get(key).channels(), key);
            if (Texts.get(key).type() == MessageType.ERROR) assertEquals("none", yaml.getString(key + ".sound"), key);
            if (!key.startsWith("reload.") && !key.startsWith("menu.")) {
                assertFalse(Texts.get(key).plain().contains("Research -") || Texts.get(key).plain().contains("[Research]"), key);
                assertNotEquals(MessageType.STAFF, Texts.get(key).type(), key);
            }
        }
    }

    @Test void theOldLiveFileKeepsItsWordingAndLinesItLacksComeFromTheJar() throws IOException {
        String live = Files.readString(OLD_FILE);
        load(live);
        YamlConfiguration old = YamlConfiguration.loadConfiguration(OLD_FILE.toFile());
        for (String key : keys(shipped())) {
            String wording = old.getString(key);
            if (wording == null) {
                assertFalse(Texts.get(key).plain().isBlank(), key);
            } else {
                assertEquals(wording.replaceAll("#[0-9a-f]{6}", ""), Texts.get(key).plain(), key);
            }
        }
        // The one line someone changed on the servers.
        assertEquals("§x§7§a§7§0§6§aStatus: §x§c§4§5§7§4§9Rejected", Texts.item("aspect.status_rejected"));
        // The old prefix named the plugin; it is reported to staff and never shown.
        assertEquals(1, Texts.problems().size(), Texts.problems()::toString);
        assertTrue(Texts.problems().getFirst().startsWith("prefix"));
        assertEquals(live, Files.readString(folder.resolve("messages.yml")));
        assertEquals(Set.of(Channel.ACTION_BAR), Texts.get("station.in_use").channels());
    }

    @Test void aMissingLineFallsBackToTheJarWhateverTheRestOfTheOldFileHolds() throws IOException {
        for (String key : keys(shipped())) {
            YamlConfiguration old = YamlConfiguration.loadConfiguration(OLD_FILE.toFile());
            old.set(key, null);
            load(old.saveToString());
            assertEquals(jar(key), Texts.get(key).plain(), key);
        }
    }

    @Test void aBlankTextStaysBlankAndNeverShowsItsKey() throws IOException {
        YamlConfiguration blank = new YamlConfiguration();
        for (String key : keys(shipped())) blank.set(key, "");
        load(blank.saveToString());
        try (SentMessages sent = SentMessages.record()) {
            for (String key : keys(shipped())) {
                Texts.send(player, key);
                assertEquals("", Texts.item(key), key);
                assertEquals(List.of(), Texts.lore(key), key);
            }
            sent.assertNothingSent();
        }
    }

    @Test void aTextOfOnlySpacesIsNotSent() throws IOException {
        YamlConfiguration spaces = new YamlConfiguration();
        for (String key : keys(shipped())) spaces.set(key, " ");
        load(spaces.saveToString());
        try (SentMessages sent = SentMessages.record()) {
            for (String key : keys(shipped())) Texts.send(player, key);
            sent.assertNothingSent();
        }
    }

    @Test void reloadProblemsReachStaffEvenWhenTheirTextIsBlank() throws IOException {
        CommandSender staff = mock(CommandSender.class);
        load("reload: {failed: ' ', problem: 'Custom {problem}'}");
        try (SentMessages sent = SentMessages.record()) {
            Texts.sendProblem(staff, "reload.failed");
            sent.assertSent(staff, MessageType.STAFF, "Reload failed. Check the console for errors.");
            Texts.sendProblem(staff, "reload.problem", Arg.text("problem", "x"));
            sent.assertSent(staff, MessageType.STAFF, "Custom x");
        }
    }

    @Test void aBrokenFileKeepsTheTextsItHadAndIsReported() throws IOException {
        load("menu: {station_title: Laboratory}");
        assertTrue(Texts.problems().isEmpty());
        assertEquals("Laboratory", ChatColor.stripColor(Texts.title("menu.station_title")));
        Files.writeString(folder.resolve("messages.yml"), "menu: [\n");
        Texts.reload();
        assertFalse(Texts.problems().isEmpty());
        assertEquals("Laboratory", ChatColor.stripColor(Texts.title("menu.station_title")));
    }

    @Test void menuTextsUseDarkTitlesNonItalicNamesAndTheSharedCancelButton() {
        assertEquals("§x§6§b§4§a§1§2Research Station", Texts.title("menu.station_title"));
        assertEquals("Cancel", ChatColor.stripColor(Texts.button("cancel")));
        assertEquals("Warning: The project will not be refunded!",
                ChatColor.stripColor(Texts.lore("station.scrap_warning").getFirst()));
        // A name that starts with a colour code is not shown in italics.
        for (String key : keys(shipped())) assertTrue(Texts.item(key).startsWith("§"), key);
    }

    @Test void placeholdersKeepNameColoursAndShowTheSameWordsAsBefore() {
        for (var expected : Map.of(
                "experiment.confirmed", "Aspect confirmed: Light",
                "result.granted", "You received Light.").entrySet()) {
            var message = Texts.get(expected.getKey(), Arg.trusted("aspect", "#FCEDC0Light"), Arg.trusted("item", "#FCEDC0Light"));
            assertEquals(expected.getValue(), message.plain());
            assertTrue(message.legacy().contains("§x§f§c§e§d§c§0Light"), message.legacy());
        }
    }

    private static String jar(String key) {
        YamlConfiguration yaml = shipped();
        String text = yaml.isConfigurationSection(key) ? yaml.getString(key + ".text") : yaml.getString(key);
        return text.replace("<bar>", " | ").replaceAll("</?[a-z]+>", "");
    }

    private static YamlConfiguration shipped() {
        return YamlConfiguration.loadConfiguration(new InputStreamReader(
                TextsTest.class.getResourceAsStream("/messages.yml"), StandardCharsets.UTF_8));
    }

    private static Set<String> keys(YamlConfiguration yaml) {
        Set<String> keys = new TreeSet<>();
        for (String group : yaml.getKeys(false)) {
            for (String key : yaml.getConfigurationSection(group).getKeys(false)) keys.add(group + "." + key);
        }
        return keys;
    }
}
