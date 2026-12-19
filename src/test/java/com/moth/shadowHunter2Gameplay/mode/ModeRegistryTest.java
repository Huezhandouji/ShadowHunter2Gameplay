package com.moth.shadowHunter2Gameplay.mode;

import lombok.val;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ModeRegistryTest {

    @Test
    void keepsRegistrationOrder() {
        val conquest = new FakeMode("conquest");
        val bossWar = new FakeMode("bosswar");
        val registry = new ModeRegistry(List.of(conquest, bossWar));

        assertEquals(List.of(conquest, bossWar), registry.all());
    }

    @Test
    void returnsTheModeOfAnId() {
        val bossWar = new FakeMode("bosswar");
        val registry = new ModeRegistry(List.of(bossWar));

        assertEquals(bossWar, registry.get("bosswar"));
    }

    @Test
    void returnsNullForAnUnregisteredId() {
        val registry = new ModeRegistry(List.of(new FakeMode("bosswar")));

        assertNull(registry.get("conquest"));
        assertNull(registry.get("BossWar"));
    }

    @Test
    void rejectsDuplicateIds() {
        val error = assertThrows(IllegalArgumentException.class,
                () -> new ModeRegistry(List.of(new FakeMode("bosswar"), new FakeMode("bosswar"))));

        assertEquals("duplicate mode id \"bosswar\": " + FakeMode.class.getName() + " and " + FakeMode.class.getName(),
                error.getMessage());
    }

    @Test
    void rejectsANullMode() {
        assertThrows(NullPointerException.class, () -> new ModeRegistry(Collections.singletonList(null)));
    }
}
