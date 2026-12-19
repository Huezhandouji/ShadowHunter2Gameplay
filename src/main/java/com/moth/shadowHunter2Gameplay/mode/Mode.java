package com.moth.shadowHunter2Gameplay.mode;

import com.laktone.minigame.IMiniGame;
import com.laktone.util.config.ConfigReader;
import com.moth.shadowHunter2Gameplay.config.MapModeCombinationConfig;
import com.moth.shadowHunter2Gameplay.config.ModeSpecificConfig;
import lombok.Getter;
import org.bukkit.configuration.InvalidConfigurationException;
import org.jetbrains.annotations.NotNull;

/**
 * 一种玩法模式。模式是代码而不是数据：无状态，启动时登记，不随配置重载变化。
 * <p>负责两件事：解析本模式的 specific_config；用一个组合的信封创建游戏。
 * <p>id 同时是组合目录下本模式的目录名，拼写规则见 {@link CombinationIds}。
 *
 * @param <C> 本模式的专属配置类型
 */
public abstract class Mode<C extends ModeSpecificConfig> {

    @Getter
    private final String id;

    public Mode(@NotNull String id) {
        if (!CombinationIds.isValidSegment(id)) {
            throw new IllegalArgumentException("mode id must match " + CombinationIds.SEGMENT_REGEX
                    + ", got \"" + id + "\" (" + getClass().getName() + ")");
        }
        this.id = id;
    }

    /**
     * 解析本模式的 specific_config。
     *
     * @param reader 以 specific_config 为节点的读取器
     * @return 模式专属配置
     * @throws InvalidConfigurationException 配置缺失或不合法
     */
    public abstract @NotNull C parseSpecificConfig(@NotNull ConfigReader reader) throws InvalidConfigurationException;

    /**
     * 用一个组合的信封创建游戏。竞技场由游戏自己在需要时创建。
     *
     * @param combination 要开的那个组合
     * @return 尚未 launch 的游戏
     */
    public abstract @NotNull IMiniGame createGame(@NotNull MapModeCombinationConfig<C> combination);

}
