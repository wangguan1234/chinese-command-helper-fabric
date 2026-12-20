package cn.wangguan.commandhelper.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.HashSet;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class CommandCatalogTest {
    static Stream<CommandSpec> specs(){return CommandCatalog.ALL.stream();}
    @ParameterizedTest @MethodSource("specs")
    void everyTemplateBuildsWithoutUnresolvedFields(CommandSpec spec){
        var values=spec.defaults();
        if(spec.id().equals("tp_player"))values.put("destination","wangguan123");
        String command=spec.build(values);
        assertFalse(command.contains("{"));assertFalse(command.contains("\n"));assertFalse(command.startsWith("/"));
        assertTrue(command.length()<=256);assertFalse(spec.title().isBlank());assertFalse(spec.description().isBlank());
        assertFalse(spec.fields().stream().anyMatch(field->field.label().isBlank()));
    }
    @Test void idsAreUniqueAndAllCategoriesDiscoverable(){
        assertEquals(CommandCatalog.ALL.size(),new HashSet<>(CommandCatalog.ALL.stream().map(CommandSpec::id).toList()).size());
        for(var spec:CommandCatalog.ALL)assertTrue(CommandCatalog.categories().contains(spec.category()));
    }
    @Test void noviceSearchUsesChineseAndEnglish(){
        assertTrue(CommandCatalog.find("give").matches("钻石"));
        assertTrue(CommandCatalog.find("day").matches("天亮"));
        assertTrue(CommandCatalog.find("tp_position").matches("TP"));
        assertTrue(CommandCatalog.find("effect").matches("夜视"));
        assertTrue(CommandCatalog.find("tp_position").matches("传送 坐标"));
        assertFalse(CommandCatalog.find("day").matches("不会存在的词"));
    }
    @Test void gamerulesUseTheActual26_2Names(){
        assertEquals("gamerule minecraft:advance_time false",CommandCatalog.find("freeze_time").build(Map.of()));
        assertEquals("gamerule minecraft:keep_inventory true",CommandCatalog.find("keep_inventory").build(Map.of()));
        assertEquals("time query minecraft:day",CommandCatalog.find("time_query").build(Map.of()));
    }
    @Test void humanEffectLevelOneMeansAmplifierZero(){
        CommandSpec spec=CommandCatalog.find("effect");
        var values=spec.defaults();assertEquals("effect give @s minecraft:night_vision 300 0",spec.build(values));
        values.put("level","2");assertTrue(spec.build(values).endsWith(" 1"));
        values.put("level","256");assertTrue(spec.build(values).endsWith(" 255"));
        values.put("level","0");assertThrows(IllegalArgumentException.class,()->spec.build(values));
    }
    @ParameterizedTest @ValueSource(strings={"@a","@e","Steve\nkill @e","Steve;op","a b","/op","超过十六个字符的非法玩家名字"})
    void targetFieldsCannotExpandToEveryoneOrInjectCommands(String value){
        var spec=CommandCatalog.find("give");var values=spec.defaults();values.put("target",value);
        assertThrows(IllegalArgumentException.class,()->spec.build(values));
    }
    @ParameterizedTest @ValueSource(strings={"diamond[foo=bar]","diamond{nbt:1}","stone\nkill @e","stone 64","minecraft:stone;op","minecraft:stone\\foo","钻石"})
    void itemFieldsOnlyAllowRegistryIdentifiers(String value){
        var spec=CommandCatalog.find("give");var values=spec.defaults();values.put("item",value);
        assertThrows(IllegalArgumentException.class,()->spec.build(values));
    }
    @Test void shortItemIdsExpandSafely(){
        var spec=CommandCatalog.find("give");var values=spec.defaults();values.put("item","bread");
        assertEquals("give @s minecraft:bread 64",spec.build(values));
    }
    @ParameterizedTest @ValueSource(strings={"", "1", "1 2", "1 2 3 4", "^ ~ ~", "1e3 2 3", "NaN 2 3", "30000001 2 3", "- 2 3", "~- 2 3", "1;op 2 3"})
    void rejectsMalformedOrAmbiguousCoordinates(String coordinates){
        var spec=CommandCatalog.find("tp_position");var values=spec.defaults();values.put("pos",coordinates);
        assertThrows(IllegalArgumentException.class,()->spec.build(values));
    }
    @ParameterizedTest @ValueSource(strings={"~ ~ ~","100 64 -300","~1 ~-2 ~3","^ ^ ^5","1.5 64.25 -12.3"})
    void acceptsNormalRelativeLocalAndDecimalTeleportPositions(String coordinates){
        var spec=CommandCatalog.find("tp_position");var values=spec.defaults();values.put("pos",coordinates);
        assertTrue(spec.build(values).endsWith(coordinates));
    }
    @Test void blockCoordinatesRejectFractionalWorldPositions(){
        var spec=CommandCatalog.find("fill");var values=spec.defaults();values.put("pos1","1.5 64 2");
        assertThrows(IllegalArgumentException.class,()->spec.build(values));
    }
    @Test void dangerousOperationsHaveExplicitWarnings(){
        for(String id:new String[]{"clear_inventory","kill_self","fill","setblock"})assertFalse(CommandCatalog.find(id).warning().isBlank());
    }
}
