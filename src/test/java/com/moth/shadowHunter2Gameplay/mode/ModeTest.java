package com.moth.shadowHunter2Gameplay.mode;

import lombok.val;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ModeTest {

    @Test
    void acceptsNamesMadeOfLowercaseLettersDigitsUnderscoresAndHyphens() {
        assertDoesNotThrow(() -> new FakeMode("bosswar"));
        assertDoesNotThrow(() -> new FakeMode("team_death-match2"));
        assertEquals("bosswar", new FakeMode("bosswar").getId());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "BossWar", "bosswar/example", "boss war", "首领", "a.b", "a/b"})
    void rejectsAnyOtherId(String id) {
        val error = assertThrows(IllegalArgumentException.class, () -> new FakeMode(id));
        assertEquals("mode id must match [a-z0-9_-]+, got \"" + id + "\" (" + FakeMode.class.getName() + ")",
                error.getMessage());
    }

    @Test
    void rejectsNullId() {
        assertThrows(IllegalArgumentException.class, () -> new FakeMode(null));
    }
}
