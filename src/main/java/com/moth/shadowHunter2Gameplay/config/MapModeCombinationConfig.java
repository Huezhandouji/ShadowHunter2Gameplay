package com.moth.shadowHunter2Gameplay.config;

import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;

import java.nio.file.Path;

/**
 * 一个地图-模式组合的配置，即组合配置文件里与模式无关的那部分（信封）。
 * 纯数据，没有任何方法：解析由加载器负责，创建游戏由所属模式的 {@link com.moth.shadowHunter2Gameplay.mode.Mode#createGame} 负责。
 * <p>和模式的配对保存在 {@link com.moth.shadowHunter2Gameplay.mode.MapModeCombination} 里。
 *
 * @param id             组合的 id，形如 {@code bosswar/example}，由模式目录名与文件名拼出
 * @param modeId         所属模式的 id，只用于展示
 * @param templateWorld  地图模板世界的目录，加载时已校验存在且含 level.dat
 * @param displayName    展示名称，用于投票界面
 * @param description    说明文字，用于投票界面
 * @param icon           投票界面里的图标
 * @param specificConfig 模式专属配置
 * @param <C>            模式专属配置的类型
 */
public record MapModeCombinationConfig<C extends ModeSpecificConfig>(
        @NotNull String id,
        @NotNull String modeId,
        @NotNull Path templateWorld,
        @NotNull String displayName,
        @NotNull String description,
        @NotNull Material icon,
        @NotNull C specificConfig) {
}
