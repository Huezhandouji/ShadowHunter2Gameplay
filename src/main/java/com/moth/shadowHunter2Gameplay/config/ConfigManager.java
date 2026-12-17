package com.moth.shadowHunter2Gameplay.config;

import com.moth.shadowHunter2Gameplay.config.lobby.LobbyConfig;
import lombok.val;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

public class ConfigManager {

    private final Plugin plugin;

    private LobbyConfig lobbyConfig;

    public ConfigManager(@NotNull Plugin plugin) {
        this.plugin = plugin;
    }

    public void loadConfig() throws InvalidConfigurationException {
        plugin.saveDefaultConfig();
        val mainConfig = plugin.getConfig();
        val lobbyConfigSection = mainConfig.getConfigurationSection("lobby");
        if (lobbyConfigSection == null) {
            throw new InvalidConfigurationException("Lobby config is missing!");
        }
        try {
            lobbyConfig = LobbyConfig.parse(lobbyConfigSection);
        } catch (InvalidConfigurationException e) {
            throw new InvalidConfigurationException("Lobby config is invalid: " + e.getMessage());
        }
    }
}
