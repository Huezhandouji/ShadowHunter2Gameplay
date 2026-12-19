package com.moth.shadowHunter2Gameplay;

import com.moth.shadowHunter2Gameplay.config.ConfigManager;
import com.moth.shadowHunter2Gameplay.mode.ModeRegistry;
import lombok.val;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.nio.file.Files;
import java.util.Collections;
import java.util.List;
import java.util.jar.JarFile;

public final class ShadowHunter2GameplayPlugin extends JavaPlugin {

    private ConfigManager configManager;

    @Override
    public void onEnable() {
        // 模式是代码，在这里登记；需要的依赖在构造时注入，例如：
        //   new BossWarMode(this, getServer().getServicesManager().load(ArenaService.class))
        val modes = new ModeRegistry(List.of());
        releaseDefaultCombinations();
        configManager = new ConfigManager(this, modes);
        try {
            configManager.load();
        } catch (InvalidConfigurationException e) {
            // config.yml 不合法：整个插件不可用
            getLogger().severe(e.getMessage());
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
    }

    @Override
    public void onDisable() {
        // Plugin shutdown logic
    }

    /**
     * 插件的配置。
     *
     * @return 配置管理器
     */
    @NotNull
    public ConfigManager getConfigManager() {
        return configManager;
    }

    /**
     * 把 jar 里 map_mode_combinations/ 下的默认组合文件释放到插件数据目录，已存在的不覆盖。
     * 本插件不是可读的 jar 时跳过。
     */
    private void releaseDefaultCombinations() {
        val prefix = ConfigManager.COMBINATION_DIRECTORY + "/";
        try (val jar = new JarFile(getFile())) {
            for (val entry : Collections.list(jar.entries())) {
                val name = entry.getName();
                // saveResource 在目标已存在时会打告警，所以先判断
                if (entry.isDirectory() || !name.startsWith(prefix) || Files.exists(getDataPath().resolve(name))) {
                    continue;
                }
                saveResource(name, false);
            }
        } catch (IOException e) {
            getLogger().warning("Could not read the plugin file; default map-mode combinations are not released: " + e);
        }
    }
}
