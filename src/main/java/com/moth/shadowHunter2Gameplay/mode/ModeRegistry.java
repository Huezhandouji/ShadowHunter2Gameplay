package com.moth.shadowHunter2Gameplay.mode;

import lombok.val;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 全部已登记模式的表。模式是代码，这张表在插件启用时建好后不再变化，也不随配置重载重建。
 * <p>构造后不可变。
 */
public final class ModeRegistry {

    // 以模式 id 为键，顺序即登记顺序
    private final Map<String, Mode<?>> modes;

    /**
     * 用全部模式建表。
     *
     * @param modes 要登记的模式
     * @throws IllegalArgumentException 两个模式的 id 相同
     */
    public ModeRegistry(@NotNull Collection<? extends Mode<?>> modes) {
        Objects.requireNonNull(modes, "modes");
        val table = new LinkedHashMap<String, Mode<?>>();
        for (val mode : modes) {
            Objects.requireNonNull(mode, "mode");
            val previous = table.putIfAbsent(mode.getId(), mode);
            if (previous != null) {
                throw new IllegalArgumentException("duplicate mode id \"" + mode.getId() + "\": "
                        + previous.getClass().getName() + " and " + mode.getClass().getName());
            }
        }
        this.modes = Collections.unmodifiableMap(table);
    }

    /**
     * 按 id 取模式。
     *
     * @param id 模式的 id
     * @return 该 id 的模式；没有登记返回 null
     */
    public @Nullable Mode<?> get(@NotNull String id) {
        Objects.requireNonNull(id, "id");
        return modes.get(id);
    }

    /**
     * 全部模式。
     *
     * @return 不可变的列表，顺序即登记顺序
     */
    public @NotNull List<Mode<?>> all() {
        return List.copyOf(modes.values());
    }
}
