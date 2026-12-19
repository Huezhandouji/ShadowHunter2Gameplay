package com.moth.shadowHunter2Gameplay.config;

import com.moth.shadowHunter2Gameplay.mode.MapModeCombinationRegistry;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Objects;

/**
 * 一次加载得到的配置快照。
 * <p>不可变。重载时整个替换，持有旧快照的对局和投票不受影响。
 *
 * @param lobby        大厅配置
 * @param combinations 当前可开的全部组合
 * @param warnings     加载过程中产生的问题，都已写入日志
 */
public record ConfigSnapshot(
        @NotNull LobbyConfig lobby,
        @NotNull MapModeCombinationRegistry combinations,
        @NotNull List<String> warnings) {

    public ConfigSnapshot {
        Objects.requireNonNull(lobby, "lobby");
        Objects.requireNonNull(combinations, "combinations");
        warnings = List.copyOf(Objects.requireNonNull(warnings, "warnings"));
    }
}
