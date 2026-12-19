package com.moth.shadowHunter2Gameplay.mode;

import lombok.val;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/**
 * 一次加载得到的全部组合，是不可变的快照。
 * <p>重载配置时整个换成新的快照，持有旧快照的对局和投票不受影响。
 */
public final class MapModeCombinationRegistry {

    // 以组合 id 为键，升序
    private final Map<String, MapModeCombination<?>> combinations;

    /**
     * 用全部组合建表。
     *
     * @param combinations 要收录的组合
     * @throws IllegalArgumentException 两个组合的 id 相同
     */
    public MapModeCombinationRegistry(@NotNull Collection<? extends MapModeCombination<?>> combinations) {
        Objects.requireNonNull(combinations, "combinations");
        val table = new TreeMap<String, MapModeCombination<?>>();
        for (val combination : combinations) {
            Objects.requireNonNull(combination, "combination");
            val id = combination.config().id();
            if (table.putIfAbsent(id, combination) != null) {
                throw new IllegalArgumentException("duplicate combination id \"" + id + "\"");
            }
        }
        this.combinations = Collections.unmodifiableMap(table);
    }

    /**
     * 按 id 取组合。
     *
     * @param id 组合的 id，形如 {@code bosswar/example}
     * @return 该 id 的组合；没有加载返回 null
     */
    public @Nullable MapModeCombination<?> get(@NotNull String id) {
        Objects.requireNonNull(id, "id");
        return combinations.get(id);
    }

    /**
     * 全部组合。
     *
     * @return 不可变的列表，按 id 升序
     */
    public @NotNull List<MapModeCombination<?>> all() {
        return List.copyOf(combinations.values());
    }

    /**
     * 组合的个数。
     *
     * @return 个数
     */
    public int size() {
        return combinations.size();
    }
}
