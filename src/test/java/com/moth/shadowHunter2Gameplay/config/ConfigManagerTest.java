package com.moth.shadowHunter2Gameplay.config;

import com.moth.shadowHunter2Gameplay.mode.FakeMode;
import com.moth.shadowHunter2Gameplay.mode.Mode;
import com.moth.shadowHunter2Gameplay.mode.ModeRegistry;
import lombok.val;
import org.bukkit.Material;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

// 不起服务器就能跑：依赖服务端的两处（取世界、Material.isItem()）不在这里测
class ConfigManagerTest {

    // 一个各字段都合法的组合文件
    private static final String VALID = """
            world: arena1
            specific_config:
              boss_life_number: 5
            """;

    // 一个组合都没有时追加的那条问题
    private static final String NONE_AVAILABLE =
            "map_mode_combinations: no map-mode combinations are available; games cannot start";

    private static final String BAD_FILE_NAME = "file name must be <name>.yml or <name>.yaml, "
            + "with the name matching [a-z0-9_-]+ (skipped)";

    // 模拟插件数据目录：组合目录与模板世界目录
    @TempDir
    Path dataFolder;

    private Path combinations;
    private Path maps;

    @BeforeEach
    void setUp() throws IOException {
        combinations = dataFolder.resolve(ConfigManager.COMBINATION_DIRECTORY);
        maps = dataFolder.resolve("worlds");
        Files.createDirectories(combinations);
        Files.createDirectories(maps);
    }

    @Test
    void loadsAValidCombinationAndFillsInDefaults() throws IOException {
        template("arena1");
        file("bosswar", "example.yaml", VALID);

        val result = scan(new FakeMode("bosswar"));

        assertEquals(List.of(), result.problems());
        val combination = result.combinations().get("bosswar/example");
        assertNotNull(combination);
        assertEquals("bosswar", combination.mode().getId());
        val config = combination.config();
        assertEquals("bosswar/example", config.id());
        assertEquals("bosswar", config.modeId());
        assertEquals(maps.resolve("arena1").normalize(), config.templateWorld());
        assertEquals("bosswar/example", config.displayName());
        assertEquals("", config.description());
        assertEquals(Material.MAP, config.icon());
        assertEquals(new FakeMode.Config(5), config.specificConfig());
    }

    @Test
    void readsTheOptionalFields() throws IOException {
        template("arena1");
        file("bosswar", "example.yml", """
                enabled: true
                world: arena1
                display_name: 首领战
                description: 打首领
                icon: stone
                specific_config:
                  boss_life_number: 3
                """);

        val result = scan(new FakeMode("bosswar"));

        assertEquals(List.of(), result.problems());
        val config = result.combinations().get("bosswar/example").config();
        assertEquals("首领战", config.displayName());
        assertEquals("打首领", config.description());
        assertEquals(Material.STONE, config.icon());
        assertEquals(new FakeMode.Config(3), config.specificConfig());
    }

    @Test
    void aDisabledCombinationIsNotParsed() throws IOException {
        // 关闭的组合其余内容故意写错：既不解析也不报错
        file("bosswar", "off.yaml", """
                enabled: false
                world: [not, a, string]
                specific_config: 5
                """);
        val mode = new FakeMode("bosswar");

        val result = scan(mode);

        assertEquals(0, result.combinations().size());
        assertEquals(0, mode.parseCount());
        assertEquals(List.of(NONE_AVAILABLE), messages(result));
    }

    @Test
    void aMissingWorldIsSkipped() throws IOException {
        file("bosswar", "example.yaml", """
                specific_config:
                  boss_life_number: 5
                """);

        assertEquals(List.of("bosswar/example: world: missing (skipped)", NONE_AVAILABLE),
                messages(scan(new FakeMode("bosswar"))));
    }

    @Test
    void aTemplateWorldWithoutLevelDatIsSkipped() throws IOException {
        Files.createDirectories(maps.resolve("arena1"));
        file("bosswar", "example.yaml", VALID);

        assertEquals(List.of("bosswar/example: world: template world \"arena1\" not found under " + maps
                + " (expected a directory containing level.dat) (skipped)", NONE_AVAILABLE),
                messages(scan(new FakeMode("bosswar"))));
    }

    @Test
    void anInvalidSpecificConfigIsSkipped() throws IOException {
        template("arena1");
        file("bosswar", "zero.yaml", """
                world: arena1
                specific_config:
                  boss_life_number: 0
                """);
        file("bosswar", "none.yaml", "world: arena1");

        val result = scan(new FakeMode("bosswar"));

        assertEquals(0, result.combinations().size());
        assertEquals(List.of(
                "bosswar/none: specific_config: missing (skipped)",
                "bosswar/zero: specific_config.boss_life_number: expected a positive integer, got 0 (skipped)",
                NONE_AVAILABLE), messages(result));
    }

    @Test
    void aBugInTheModeParserIsReportedWithItsCause() throws IOException {
        template("arena1");
        file("bosswar", "example.yaml", VALID);
        val bug = new NullPointerException("bug in the mode");

        val result = scan(new FakeMode("bosswar", bug));

        assertEquals(0, result.combinations().size());
        val problems = result.problems();
        assertEquals(2, problems.size());
        assertEquals("bosswar/example: could not be parsed because of an internal error (skipped)",
                problems.get(0).message());
        assertSame(bug, problems.get(0).cause());
        assertNull(problems.get(1).cause());
    }

    @Test
    void aDirectoryOfAnUnknownModeIsSkipped() throws IOException {
        file("conquest", "example.yaml", VALID);
        file("BossWar", "example.yaml", VALID);

        // 目录按名称排序，大写在前
        assertEquals(List.of(
                "map_mode_combinations/BossWar: unknown mode (skipped; did you mean \"bosswar\"?)",
                "map_mode_combinations/conquest: unknown mode (skipped)",
                NONE_AVAILABLE), messages(scan(new FakeMode("bosswar"))));
    }

    @Test
    void aFileWhoseNameIsNotAllowedIsSkipped() throws IOException {
        template("arena1");
        file("bosswar", "Example.yaml", VALID);
        file("bosswar", "exa mple.yml", VALID);
        file("bosswar", "notes.txt", "not a combination");

        assertEquals(List.of(
                "map_mode_combinations/bosswar/Example.yaml: " + BAD_FILE_NAME,
                "map_mode_combinations/bosswar/exa mple.yml: " + BAD_FILE_NAME,
                "map_mode_combinations/bosswar/notes.txt: " + BAD_FILE_NAME,
                NONE_AVAILABLE), messages(scan(new FakeMode("bosswar"))));
    }

    @Test
    void aDuplicateStemKeepsTheFirstFile() throws IOException {
        template("arena1");
        file("bosswar", "dupe.yml", VALID.replace("boss_life_number: 5", "boss_life_number: 7"));
        file("bosswar", "dupe.yaml", VALID);

        val result = scan(new FakeMode("bosswar"));

        assertEquals(new FakeMode.Config(5), result.combinations().get("bosswar/dupe").config().specificConfig());
        assertEquals(List.of("bosswar/dupe: duplicate id, already loaded from "
                + "\"map_mode_combinations/bosswar/dupe.yaml\" (skipped)"), messages(result));
    }

    @Test
    void nestedDirectoriesAreSkippedAndHiddenEntriesAreIgnored() throws IOException {
        template("arena1");
        Files.createDirectories(combinations.resolve("bosswar/nested"));
        Files.createDirectories(combinations.resolve(".git"));
        file("bosswar", ".example.yaml.swp", "not yaml: [");
        file(".hidden", "example.yaml", VALID);
        file("bosswar", "example.yaml", VALID);

        assertEquals(List.of("map_mode_combinations/bosswar/nested: nested directories are not scanned (skipped)"),
                messages(scan(new FakeMode("bosswar"))));
    }

    @Test
    void unknownTopLevelKeysAreReportedButTheCombinationIsStillLoaded() throws IOException {
        template("arena1");
        file("bosswar", "example.yaml", """
                enable: false
                world: arena1
                wolrd: typo
                specific_config:
                  boss_life_number: 5
                """);

        val result = scan(new FakeMode("bosswar"));

        assertEquals(1, result.combinations().size());
        assertEquals(List.of(
                "bosswar/example: unknown key \"enable\" (ignored; did you mean \"enabled\"?)",
                "bosswar/example: unknown key \"wolrd\" (ignored)"), messages(result));
    }

    @Test
    void filesThatAreNotValidYamlAreSkipped() throws IOException {
        file("bosswar", "flow.yaml", "enabled: [unclosed");
        file("bosswar", "scalar.yaml", "just a string");
        file("bosswar", "empty.yaml", "");

        val messages = messages(scan(new FakeMode("bosswar")));

        assertEquals(4, messages.size());
        assertEquals("bosswar/empty: world: missing (skipped)", messages.get(0));
        assertTrue(messages.get(1).startsWith("bosswar/flow: while parsing"), messages.get(1));
        assertEquals("bosswar/scalar: Top level is not a Map. (skipped)", messages.get(2));
        assertEquals(NONE_AVAILABLE, messages.get(3));
    }

    @Test
    void anIconThatIsNotAllowedIsSkipped() throws IOException {
        template("arena1");
        file("bosswar", "not_item.yaml", VALID.replaceFirst("world", "icon: water\nworld"));
        file("bosswar", "number.yaml", VALID.replaceFirst("world", "icon: 5\nworld"));
        file("bosswar", "unknown.yaml", VALID.replaceFirst("world", "icon: NOT_A_MATERIAL\nworld"));

        assertEquals(List.of(
                "bosswar/not_item: icon: \"water\" is not an item (skipped)",
                "bosswar/number: icon: expected a string, got 5 (skipped)",
                "bosswar/unknown: icon: unknown material \"NOT_A_MATERIAL\" (skipped)",
                NONE_AVAILABLE), messages(scan(new FakeMode("bosswar"))));
    }

    @Test
    void aFileDirectlyUnderTheCombinationDirectoryIsSkipped() throws IOException {
        Files.writeString(combinations.resolve("loose.yaml"), VALID);

        assertEquals(List.of("map_mode_combinations/loose.yaml: not a mode directory; "
                + "combination files must be placed in a mode directory (skipped)", NONE_AVAILABLE),
                messages(scan(new FakeMode("bosswar"))));
    }

    @Test
    void aMissingCombinationDirectoryIsReported() throws IOException {
        Files.delete(combinations);

        val result = scan(new FakeMode("bosswar"));

        assertEquals(0, result.combinations().size());
        assertEquals(List.of("map_mode_combinations: directory not found; no map-mode combinations loaded"),
                messages(result));
    }

    @Test
    void combinationsAreSortedByIdAcrossModes() throws IOException {
        template("arena1");
        file("conquest", "c.yaml", VALID);
        file("bosswar", "b.yml", VALID);
        file("bosswar", "a.yaml", VALID);

        val registry = scan(new FakeMode("conquest"), new FakeMode("bosswar")).combinations();

        assertEquals(List.of("bosswar/a", "bosswar/b", "conquest/c"),
                registry.all().stream().map(combination -> combination.config().id()).toList());
        assertEquals(3, registry.size());
    }

    // ===== 工具 =====

    // 在模式目录下写一个组合文件
    private Path file(String mode, String name, String content) throws IOException {
        val directory = combinations.resolve(mode);
        Files.createDirectories(directory);
        return Files.writeString(directory.resolve(name), content);
    }

    // 建一个含 level.dat 的模板世界
    private void template(String name) throws IOException {
        val directory = maps.resolve(name);
        Files.createDirectories(directory);
        Files.createFile(directory.resolve("level.dat"));
    }

    // 代替 Material.isItem()：它需要服务端，离线时用这个判断验证被拒绝的图标
    private static final Predicate<Material> IS_ITEM = material -> material != Material.WATER;

    private ConfigManager.LoadResult scan(Mode<?>... modes) {
        return ConfigManager.scan(combinations, maps, new ModeRegistry(List.of(modes)), IS_ITEM);
    }

    // 全部问题的描述
    private static List<String> messages(ConfigManager.LoadResult result) {
        return result.problems().stream().map(ConfigManager.LoadProblem::message).toList();
    }
}
