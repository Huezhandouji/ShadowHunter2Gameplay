package com.moth.shadowHunter2Gameplay.config;

/**
 * 模式专属配置，对应组合配置文件里的 specific_config。
 * <p>每种模式用一个不可变的 record 实现它，并提供一个 static parse(ConfigReader)。
 * 实现类只承载数据，不含 World、Location 或 Plugin：位置用 Vector，区域用 IUnworldedRegion。
 */
public interface ModeSpecificConfig {
}
