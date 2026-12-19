package com.moth.shadowHunter2Gameplay.mode;

import com.moth.shadowHunter2Gameplay.config.MapModeCombinationConfig;
import lombok.val;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MapModeCombinationRegistryTest {

    @Test
    void sortsById() {
        val registry = new MapModeCombinationRegistry(List.of(
                combination("conquest", "c"),
                combination("bosswar", "b"),
                combination("bosswar", "a")));

        assertEquals(List.of("bosswar/a", "bosswar/b", "conquest/c"),
                registry.all().stream().map(combination -> combination.config().id()).toList());
    }

    @Test
    void returnsTheCombinationOfAnId() {
        val combination = combination("bosswar", "a");
        val registry = new MapModeCombinationRegistry(List.of(combination));

        assertEquals(combination, registry.get("bosswar/a"));
        assertNull(registry.get("bosswar/b"));
        assertEquals(1, registry.size());
    }

    @Test
    void isEmptyWhenBuiltFromNothing() {
        val registry = new MapModeCombinationRegistry(List.of());

        assertEquals(List.of(), registry.all());
        assertEquals(0, registry.size());
    }

    @Test
    void rejectsDuplicateIds() {
        val error = assertThrows(IllegalArgumentException.class,
                () -> new MapModeCombinationRegistry(List.of(combination("bosswar", "a"), combination("bosswar", "a"))));

        assertEquals("duplicate combination id \"bosswar/a\"", error.getMessage());
    }

    @Test
    void rejectsANullCombination() {
        assertThrows(NullPointerException.class, () -> new MapModeCombinationRegistry(Collections.singletonList(null)));
    }

    // 一个合法的配对：模式和信封属于同一个模式
    static MapModeCombination<FakeMode.Config> combination(String modeId, String name) {
        val mode = new FakeMode(modeId);
        val config = new MapModeCombinationConfig<>(modeId + "/" + name, modeId, Path.of("maps", name),
                name, "", Material.MAP, new FakeMode.Config(1));
        return new MapModeCombination<>(mode, config);
    }
}
