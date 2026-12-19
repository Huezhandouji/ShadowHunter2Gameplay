package com.moth.shadowHunter2Gameplay.mode;

import com.moth.shadowHunter2Gameplay.config.MapModeCombinationConfig;
import com.moth.shadowHunter2Gameplay.config.ModeSpecificConfig;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * 一个可开的组合：一种模式和它解析出的一个信封。
 * <p>纯数据。模式和信封分开存放时类型都是 {@code <?>}，编译器无法再确认是同一个 {@code C}，所以在这里配成一对。
 * <p>创建游戏不在这里做，开局只走 GameManager。
 *
 * @param mode   解析出信封的模式
 * @param config 该组合的信封
 * @param <C>    模式专属配置的类型
 */
public record MapModeCombination<C extends ModeSpecificConfig>(
        @NotNull Mode<C> mode,
        @NotNull MapModeCombinationConfig<C> config) {

    public MapModeCombination {
        Objects.requireNonNull(mode, "mode");
        Objects.requireNonNull(config, "config");
        if (!mode.getId().equals(config.modeId())) {
            throw new IllegalArgumentException("combination " + config.id() + " declares mode '"
                    + config.modeId() + "' but is paired with mode '" + mode.getId() + "'");
        }
    }
}
