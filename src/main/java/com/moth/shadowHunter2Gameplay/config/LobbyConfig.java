package com.moth.shadowHunter2Gameplay.config;

import com.laktone.util.config.ConfigReader;
import com.laktone.util.region.IUnworldedRegion;
import com.laktone.util.region.IWorldedRegion;
import lombok.val;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.jetbrains.annotations.NotNull;

public record LobbyConfig(
        @NotNull IWorldedRegion bound,
        @NotNull Location spawn,
        long countdown,
        boolean enableReady,
        boolean enableMapModeVote,
        int mapModeCombinationAmount,
        int minPlayers,
        int maxPlayers
) {

    /**
     * 从大厅配置部分解析大厅配置对象。
     *
     * @param section config.yml 里的 lobby 配置部分
     * @throws InvalidConfigurationException 配置字段缺失或不合法，message 形如 {@code lobby.<路径>: <原因>}
     */
    public static @NotNull LobbyConfig parse(@NotNull ConfigurationSection section) throws InvalidConfigurationException {
        // world 仍直接从配置部分读：ConfigReader 只在读有世界区域时才取世界
        val reader = ConfigReader.of(section, "lobby");

        // bound 只描述形状，所属世界取自大厅的 world 字段
        val unworldedBound = reader.section("bound").unworldedRegion();
        val worldName = section.getString("world");
        val world = worldName == null ? null : Bukkit.getWorld(worldName);
        if (world == null) {
            throw reader.invalid("world", "missing or not loaded" + (worldName == null ? "" : ": \"" + worldName + "\""));
        }
        val bound = unworldedBound.toWorldedRegion(world);

        // spawn 只写坐标，所属世界与 bound 一样取自大厅的 world 字段
        val spawn = reader.vector("spawn").toLocation(world);

        val countdown = reader.positiveLong("countdown");
        val enableReady = reader.bool("enable_ready");

        val mapModeVote = reader.section("map_mode_vote");
        val enableMapModeVote = mapModeVote.bool("enabled");
        val mapModeCombinationAmount = mapModeVote.positiveInt("map_mode_combination_amount");

        val minPlayers = reader.positiveInt("min_players");
        val maxPlayers = reader.positiveInt("max_players");
        if (minPlayers > maxPlayers) {
            throw reader.invalid("min_players",
                    "must not be greater than max_players (" + minPlayers + " > " + maxPlayers + ")");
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
