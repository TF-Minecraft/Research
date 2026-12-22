package net.tfminecraft.research;

import net.tfminecraft.research.model.*;
import net.tfminecraft.research.util.GuiText;
import org.bukkit.ChatColor;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class ResearchTextAndModelTest {
    private ResearchTestState state;
    @BeforeEach void setup() throws Exception { state = new ResearchTestState(); }
    @AfterEach void teardown() throws Exception { state.close(); }
    @Test void aspectTextKeepsItsOwnLookUntilConfirmedOrRejected() {
        assertEquals("",GuiText.format(null)); assertEquals("label",GuiText.format("label"));
        assertEquals(List.of(),GuiText.formatLoreLines(null)); assertEquals(List.of(),GuiText.formatLoreLines(List.of()));
        assertEquals(List.of("one",""),GuiText.formatLoreLines(Arrays.asList("one",null)));
        for (var style : GuiText.AspectNameStyle.values()) assertEquals("name",ChatColor.stripColor(GuiText.aspectName(style,"§aname")));
        assertEquals("§aname",GuiText.aspectName(GuiText.AspectNameStyle.PLAIN,"§aname"));
        assertFalse(GuiText.aspectName(GuiText.AspectNameStyle.CONFIRMED,"§aname").contains("§a"));
        assertEquals("",GuiText.aspectName(GuiText.AspectNameStyle.PLAIN,null));
    }

    @Test void completionEventPublishesStablePluginApi() {
        var player = org.mockito.Mockito.mock(org.bukkit.entity.Player.class);
        var event = new net.tfminecraft.research.event.ResearchCompleteEvent(player,"input","output","v.paper");
        assertSame(player,event.getPlayer()); assertEquals("input",event.getInputId());
        assertEquals("output",event.getOutputId()); assertEquals(event.getOutputId(),event.getProjectId());
        assertEquals("v.paper",event.getResultItemRef());
        assertSame(net.tfminecraft.research.event.ResearchCompleteEvent.getHandlerList(),event.getHandlers());
    }
    @Test void modelAccessorsExposeConfiguredValuesAndDefensiveCollections() throws Exception {
        YamlConfiguration config = new YamlConfiguration();
        config.loadFromString("""
                name: Flame
                lore: [first]
                display: {item: v.paper}
                grid_color: RED
                primary_items: [v.paper, ' ']
                secondary_items: [v.stone]
                """);
        AspectDef aspect = new AspectDef("fire",config);
        assertEquals("fire",aspect.getId()); assertEquals("Flame",aspect.getName()); assertEquals("RED",aspect.getGridColor());
        assertEquals("vanilla.RED_STAINED_GLASS_PANE",aspect.getPulseColorRef());
        List<String> lore = aspect.getLore(); lore.clear(); assertEquals(List.of("first"),aspect.getLore());
        assertEquals(List.of("v.paper"),aspect.getPrimaryItems()); assertEquals(List.of("v.stone"),aspect.getSecondaryItems());
        ResultTemplateDef empty = new ResultTemplateDef("empty",(org.bukkit.configuration.ConfigurationSection)null);
        assertEquals("empty",empty.getId()); assertTrue(empty.getOutputs().isEmpty());
        config.loadFromString("product_reveal: {base_after_confirmed_aspects: 2}\naspects: {fire: scalar}\n");
        OutputDef output = new OutputDef("out",config);
        assertEquals(2,output.getProductRevealAfterConfirmedAspects());
        assertNotNull(output.getAspects().get("fire"));
        assertThrows(UnsupportedOperationException.class, () -> output.getAspects().clear());
    }
}
