package com.moth.shadowHunter2Gameplay.mode;

import com.laktone.minigame.IMiniGame;
import com.moth.shadowHunter2Gameplay.config.MapModeCombinationConfig;
import com.moth.shadowHunter2Gameplay.config.ModeSpecificConfig;
import lombok.val;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MapModeCombinationTest {

    @Test
    void pairsAModeWithTheConfigItParsed() {
        val mode = new FakeMode("bosswar");
        val combination = new MapModeCombination<>(mode, configOf(mode, "bosswar/example"));

        assertEquals(mode, combination.mode());
        assertEquals("bosswar/example", combination.config().id());
    }

    @Test
    void rejectsAConfigThatDeclaresAnotherMode() {
        val mode = new FakeMode("bosswar");
        val config = new MapModeCombinationConfig<>("conquest/example", "conquest", Path.of("maps", "example"),
                "example", "", Material.MAP, new FakeMode.Config(1));

        val error = assertThrows(IllegalArgumentException.class, () -> new MapModeCombination<>(mode, config));

        assertEquals("combination conquest/example declares mode 'conquest' but is paired with mode 'bosswar'",
                error.getMessage());
    }

    @Test
    void rejectsNull() {
        val mode = new FakeMode("bosswar");

        assertThrows(NullPointerException.class, () -> new MapModeCombination<>(null, configOf(mode, "bosswar/a")));
        assertThrows(NullPointerException.class, () -> new MapModeCombination<>(mode, null));
    }

    // 开局入口的写法：泛型方法在调用处捕获 <?>
    @Test
    void aCombinationFetchedAsAWildcardCanCreateItsGame() {
        val registry = new MapModeCombinationRegistry(
                List.of(MapModeCombinationRegistryTest.combination("bosswar", "a")));

        val game = start(registry.get("bosswar/a"));

        assertNotNull(game);
    }

    private static <C extends ModeSpecificConfig> IMiniGame start(MapModeCombination<C> combination) {
        return combination.mode().createGame(combination.config());
    }

    private static MapModeCombinationConfig<FakeMode.Config> configOf(FakeMode mode, String id) {
        return new MapModeCombinationConfig<>(id, mode.getId(), Path.of("maps", "example"), "example", "",
                Material.MAP, new FakeMode.Config(1));
    }
}
