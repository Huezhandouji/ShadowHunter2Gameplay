package com.moth.shadowHunter2Gameplay.mode;

import com.laktone.minigame.IMiniGame;
import com.laktone.minigame.module.IGameModuleManager;
import com.laktone.minigame.stage.IGameStageManager;
import com.laktone.util.config.ConfigReader;
import com.moth.shadowHunter2Gameplay.config.MapModeCombinationConfig;
import com.moth.shadowHunter2Gameplay.config.ModeSpecificConfig;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * 测试用的模式：专属配置只有一个 boss_life_number，并记下解析被调用的次数。
 * bug 不为 null 时解析抛出它，用来模拟模式代码自身的错误。
 */
public class FakeMode extends Mode<FakeMode.Config> {

    /**
     * 测试用的模式专属配置。
     */
    public record Config(int bossLifeNumber) implements ModeSpecificConfig {
    }

    // 解析时抛出的异常，null 表示正常解析
    private final @Nullable RuntimeException bug;

    // 解析被调用的次数
    private int parseCount;

    public FakeMode(@NotNull String id) {
        this(id, null);
    }

    public FakeMode(@NotNull String id, @Nullable RuntimeException bug) {
        super(id);
        this.bug = bug;
    }

    public int parseCount() {
        return parseCount;
    }

    @Override
    public @NotNull Config parseSpecificConfig(@NotNull ConfigReader reader) throws InvalidConfigurationException {
        parseCount++;
        if (bug != null) throw bug;
        return new Config(reader.positiveInt("boss_life_number"));
    }

    @Override
    public @NotNull IMiniGame createGame(@NotNull MapModeCombinationConfig<Config> combination) {
        return new StubGame();
    }

    /**
     * 什么都不做的游戏。
     */
    public static final class StubGame implements IMiniGame {

        @Override
        public IGameModuleManager getModuleManager() {
            return null;
        }

        @Override
        public IGameStageManager getStageManager() {
            return null;
        }

        @Override
        public Plugin getPlugin() {
            return null;
        }

        @Override
        public void launch() {
        }

        @Override
        public void terminate() {
        }

        @Override
        public State getState() {
            return State.PENDING;
        }
    }
}
