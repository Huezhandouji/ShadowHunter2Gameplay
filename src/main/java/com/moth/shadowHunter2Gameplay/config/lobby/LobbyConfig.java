package com.moth.shadowHunter2Gameplay.config.lobby;

import com.laktone.util.regionRepresentation.IRegion;
import lombok.val;
import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public record LobbyConfig(
        @NotNull IRegion bound,
        @NotNull Location spawnpoint,
        long countdown,
        boolean enableReady,
        boolean enableMapModeVote,
        int mapModeCombinationAmount,
        int minPlayers,
        int maxPlayers
) {

    /**
     * 从大厅配置部分解析大厅配置对象。
     * @throws InvalidConfigurationException 如果解析发生问题，如配置字段缺失或不合法。
     */
    public static @NotNull LobbyConfig parse(@NotNull ConfigurationSection section) throws InvalidConfigurationException {
        val boundSection = section.getConfigurationSection("bound");
        if (boundSection == null) {
            throw new InvalidConfigurationException("Missing bound configuration");
        }
        val bound = IRegion.parseFromConfigurationSection(boundSection);
        if (bound == null) {
            throw new InvalidConfigurationException("Bound configuration is invalid");
        }

        val spawn = section.getLocation("spawn");
        if (spawn == null) {
            throw new InvalidConfigurationException("Spawn location is missing or invalid");
        }

        val countdown = section.getInt("countdown");
        if (countdown <= 0) {
            throw new InvalidConfigurationException("Countdown is missing or invalid (must be positive)");
        }

        boolean enableReady;
        if (section.get("enable_ready") instanceof Boolean b1) {
            enableReady = b1;
        } else {
            throw new InvalidConfigurationException("enable_ready is missing");
        }

        val mapModeVoteSection = section.getConfigurationSection("map_mode_vote");
        if (mapModeVoteSection == null) {
            throw new InvalidConfigurationException("map_mode_vote is missing");
        }
        boolean enableMapModeVote;
        if (mapModeVoteSection.get("enabled") instanceof Boolean b2) {
            enableMapModeVote = b2;
        } else {
            throw new InvalidConfigurationException("map_mode_vote.enabled is missing");
        }
        val mapModeCombinationAmount = mapModeVoteSection.getInt("map_mode_conbination_amount");
        if (mapModeCombinationAmount <= 0) {
            throw new InvalidConfigurationException("map_mode_vote.map_mode_conbination_amount is missing or invalid (must be positive)");
        }

        val minPlayers = section.getInt("min_players");
        if (minPlayers <= 0) {
            throw new InvalidConfigurationException("min_players is missing or invalid (must be positive)");
        }
        val maxPlayers = section.getInt("max_players");
        if (maxPlayers <= 0) {
            throw new InvalidConfigurationException("max_players is missing or invalid (must be positive)");
        }

        return new LobbyConfig(
                bound,
                spawn,
                countdown,
                enableReady,
                enableMapModeVote,
                mapModeCombinationAmount,
                minPlayers,
                maxPlayers
        );
    }

}
