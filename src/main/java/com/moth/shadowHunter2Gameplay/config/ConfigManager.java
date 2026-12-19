package com.moth.shadowHunter2Gameplay.config;

import com.laktone.util.config.ConfigReader;
import com.moth.shadowHunter2Gameplay.mode.CombinationIds;
import com.moth.shadowHunter2Gameplay.mode.MapModeCombination;
import com.moth.shadowHunter2Gameplay.mode.MapModeCombinationRegistry;
import com.moth.shadowHunter2Gameplay.mode.Mode;
import com.moth.shadowHunter2Gameplay.mode.ModeRegistry;
import lombok.val;
import org.bukkit.Material;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.logging.Level;
import java.util.function.Predicate;
import java.util.regex.Pattern;

/**
 * 插件的配置：大厅配置与地图-模式组合。
 * <p>{@link #load} 读出全部配置，整体建成一个快照后才替换当前快照，所以加载失败时旧快照不变。
 * <p>错误策略：config.yml 不合法则整个插件不可用，{@link #load} 抛出异常；单个组合文件出错只跳过该文件并告警。
 * <p>只能在主线程调用。
 */
public final class ConfigManager {

    // 组合目录在插件数据目录下的位置，与 jar 内资源的路径一致
    public static final String COMBINATION_DIRECTORY = "map_mode_combinations";

    private static final String CONFIG_FILE = "config.yml";

    // config.yml 没写 maps_dir 时，模板世界放在插件数据目录下的这个目录里
    private static final String DEFAULT_MAPS_DIRECTORY = "worlds";

    private static final Material DEFAULT_ICON = Material.MAP;

    // 组合文件里信封的全部键，其余顶层键视为未知
    private static final Set<String> ENVELOPE_KEYS = Set.of(
            "enabled", "world", "display_name", "description", "icon", "specific_config");

    // 组合文件的文件名：<组合名称>.yml 或 .yaml
    private static final Pattern COMBINATION_FILE =
            Pattern.compile("(" + CombinationIds.SEGMENT_REGEX + ")\\.ya?ml");

    private final Plugin plugin;
    private final ModeRegistry modes;

    // 当前快照，成功加载过一次才非 null
    private ConfigSnapshot current;

    public ConfigManager(@NotNull Plugin plugin, @NotNull ModeRegistry modes) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.modes = Objects.requireNonNull(modes, "modes");
    }

    /**
     * 读出全部配置，成功后替换当前快照并返回。可以重复调用，即重载。
     * <p>持有旧快照的对局和投票不受影响。
     *
     * @return 新的快照
     * @throws InvalidConfigurationException config.yml 不合法，此时当前快照不变
     */
    public @NotNull ConfigSnapshot load() throws InvalidConfigurationException {
        plugin.saveDefaultConfig();
        plugin.reloadConfig();
        val main = plugin.getConfig();

        final LobbyConfig lobby;
        final Path mapsDirectory;
        try {
            val lobbySection = main.getConfigurationSection("lobby");
            if (lobbySection == null) {
                throw new InvalidConfigurationException("lobby: missing");
            }
            lobby = LobbyConfig.parse(lobbySection);
            mapsDirectory = plugin.getDataPath()
                    .resolve(ConfigReader.of(main, "").string("maps_dir", DEFAULT_MAPS_DIRECTORY))
                    .normalize();
        } catch (InvalidConfigurationException e) {
            throw new InvalidConfigurationException(CONFIG_FILE + ": " + e.getMessage());
        }

        // Material.isItem() 需要服务端的注册表，所以做成参数，离线测试传别的实现
        val result = scan(plugin.getDataPath().resolve(COMBINATION_DIRECTORY), mapsDirectory, modes, Material::isItem);
        val problems = new ArrayList<>(result.problems());

        // 交叉检查：投票候选数不能超过可用的组合数
        val available = result.combinations().size();
        if (lobby.enableMapModeVote() && lobby.mapModeCombinationAmount() > available) {
            problems.add(new LoadProblem(CONFIG_FILE + ": lobby.map_mode_vote.map_mode_combination_amount is "
                    + lobby.mapModeCombinationAmount() + " but only " + available
                    + " map-mode combination(s) are available", null));
        }

        for (val problem : problems) {
            if (problem.cause() == null) {
                plugin.getLogger().warning(problem.message());
            } else {
                plugin.getLogger().log(Level.SEVERE, problem.message(), problem.cause());
            }
        }
        plugin.getLogger().info("Loaded " + available + " map-mode combination(s), " + modes.all().size()
                + " mode(s)" + (problems.isEmpty() ? "" : ", " + problems.size() + " problem(s)"));

        val snapshot = new ConfigSnapshot(lobby, result.combinations(),
                problems.stream().map(LoadProblem::message).toList());
        current = snapshot;
        return snapshot;
    }

    /**
     * 当前快照。
     *
     * @return 最近一次成功加载得到的快照
     * @throws IllegalStateException 还没有成功加载过
     */
    public @NotNull ConfigSnapshot current() {
        if (current == null) {
            throw new IllegalStateException("configuration is not loaded; call load() first");
        }
        return current;
    }

    // ===== 以下不依赖 Plugin =====

    /**
     * 扫描组合目录，解析其中的全部组合文件。
     * <p>目录结构固定为 {@code <directory>/<模式id>/<名称>.yml}：模式目录的名称须是已登记的模式 id，
     * 只扫模式目录下第一层的 .yml 与 .yaml 文件，组合 id 为 {@code <模式id>/<名称>}。
     * <p>单个文件出错只跳过该文件并记一条问题。
     *
     * @param directory     组合目录
     * @param mapsDirectory 模板世界的根目录
     * @param modes         已登记的模式
     * @param isItem        判断材料能否用作图标，正式加载传 {@link Material#isItem()}
     * @return 组合表与加载过程中产生的问题
     */
    static @NotNull LoadResult scan(@NotNull Path directory, @NotNull Path mapsDirectory, @NotNull ModeRegistry modes,
                                    @NotNull Predicate<Material> isItem) {
        Objects.requireNonNull(directory, "directory");
        Objects.requireNonNull(mapsDirectory, "mapsDirectory");
        Objects.requireNonNull(modes, "modes");
        Objects.requireNonNull(isItem, "isItem");

        val combinations = new ArrayList<MapModeCombination<?>>();
        val problems = new ArrayList<LoadProblem>();
        // 已加载的组合 id 与它的文件，用于识别重复
        val sources = new HashMap<String, Path>();
        if (!Files.isDirectory(directory)) {
            problems.add(new LoadProblem(describe(directory, directory)
                    + ": directory not found; no map-mode combinations loaded", null));
            return new LoadResult(new MapModeCombinationRegistry(combinations), problems);
        }
        try {
            for (val entry : sortedEntries(directory)) {
                val name = entry.getFileName().toString();
                // 隐藏项与编辑器的临时文件：忽略
                if (name.startsWith(".")) continue;
                if (!Files.isDirectory(entry)) {
                    problems.add(new LoadProblem(describe(entry, directory)
                            + ": not a mode directory; combination files must be placed in a mode directory (skipped)", null));
                    continue;
                }
                val mode = modes.get(name);
                if (mode == null) {
                    val hint = findSimilarModeId(name, modes);
                    problems.add(new LoadProblem(describe(entry, directory) + ": unknown mode (skipped"
                            + (hint == null ? ")" : "; did you mean \"" + hint + "\"?)"), null));
                    continue;
                }
                try {
                    scanModeDirectory(entry, mode, mapsDirectory, isItem, combinations, sources, problems, directory);
                } catch (IOException e) {
                    problems.add(new LoadProblem(describe(entry, directory) + ": could not be listed (" + e + ")", null));
                }
            }
        } catch (IOException e) {
            problems.add(new LoadProblem(describe(directory, directory) + ": could not be listed (" + e + ")", null));
        }
        if (combinations.isEmpty()) {
            problems.add(new LoadProblem(describe(directory, directory)
                    + ": no map-mode combinations are available; games cannot start", null));
        }
        return new LoadResult(new MapModeCombinationRegistry(combinations), problems);
    }

    /**
     * 解析一个组合文件并和它的模式配对。
     *
     * @param id            组合的 id
     * @param mode          解析它的模式
     * @param root          以该文件为根的读取器
     * @param mapsDirectory 模板世界的根目录
     * @param isItem        同 {@link #scan}
     * @param <C>           模式专属配置的类型
     * @return 配好的组合
     * @throws InvalidConfigurationException 信封或模式专属配置缺失、不合法
     */
    static <C extends ModeSpecificConfig> @NotNull MapModeCombination<C> parseCombination(
            @NotNull String id, @NotNull Mode<C> mode, @NotNull ConfigReader root, @NotNull Path mapsDirectory,
            @NotNull Predicate<Material> isItem) throws InvalidConfigurationException {
        val worldName = root.string("world");
        val templateWorld = mapsDirectory.resolve(worldName).normalize();
        if (!Files.isDirectory(templateWorld) || !Files.isRegularFile(templateWorld.resolve("level.dat"))) {
            throw root.invalid("world", "template world \"" + worldName + "\" not found under " + mapsDirectory
                    + " (expected a directory containing level.dat)");
        }

        val displayName = root.string("display_name", id);
        val description = root.string("description", "");
        val iconName = root.string("icon", DEFAULT_ICON.name());
        val icon = Material.matchMaterial(iconName);
        if (icon == null) {
            throw root.invalid("icon", "unknown material \"" + iconName + "\"");
        }
        if (!isItem.test(icon)) {
            throw root.invalid("icon", "\"" + iconName + "\" is not an item");
        }

        val specificConfig = mode.parseSpecificConfig(root.section("specific_config"));
        val config = new MapModeCombinationConfig<>(id, mode.getId(), templateWorld, displayName, description, icon,
                specificConfig);
        return new MapModeCombination<>(mode, config);
    }

    // 扫描一个模式目录。directory 是组合目录，只用于生成报错里的路径
    private static void scanModeDirectory(@NotNull Path modeDirectory, @NotNull Mode<?> mode,
                                          @NotNull Path mapsDirectory, @NotNull Predicate<Material> isItem,
                                          @NotNull List<MapModeCombination<?>> combinations,
                                          @NotNull Map<String, Path> sources, @NotNull List<LoadProblem> problems,
                                          @NotNull Path directory) throws IOException {
        for (val file : sortedEntries(modeDirectory)) {
            val fileName = file.getFileName().toString();
            if (fileName.startsWith(".")) continue;
            if (Files.isDirectory(file)) {
                problems.add(new LoadProblem(describe(file, directory)
                        + ": nested directories are not scanned (skipped)", null));
                continue;
            }
            if (!Files.isRegularFile(file)) continue;
            val matcher = COMBINATION_FILE.matcher(fileName);
            if (!matcher.matches()) {
                problems.add(new LoadProblem(describe(file, directory)
                        + ": file name must be <name>.yml or <name>.yaml, with the name matching "
                        + CombinationIds.SEGMENT_REGEX + " (skipped)", null));
                continue;
            }
            val id = mode.getId() + "/" + matcher.group(1);
            val source = sources.get(id);
            if (source != null) {
                problems.add(new LoadProblem(id + ": duplicate id, already loaded from \""
                        + describe(source, directory) + "\" (skipped)", null));
                continue;
            }
            try {
                val yaml = read(file);
                val root = ConfigReader.of(yaml, "");
                // 未启用的组合不解析
                if (!root.bool("enabled", true)) continue;
                val combination = parseCombination(id, mode, root, mapsDirectory, isItem);
                // 未知顶层键不算错误，照常加载
                for (val key : yaml.getKeys(false)) {
                    if (ENVELOPE_KEYS.contains(key)) continue;
                    problems.add(new LoadProblem(id + ": unknown key \"" + key + "\" (ignored"
                            + (key.equals("enable") ? "; did you mean \"enabled\"?" : "") + ")", null));
                }
                combinations.add(combination);
                sources.put(id, file);
            } catch (IOException | InvalidConfigurationException e) {
                // 配置写错了：服主能修，告警即可
                problems.add(new LoadProblem(id + ": " + describe(e) + " (skipped)", null));
            } catch (RuntimeException e) {
                // 模式代码自身的异常：不是服主能修的，带堆栈上报
                problems.add(new LoadProblem(
                        id + ": could not be parsed because of an internal error (skipped)", e));
            }
        }
    }

    // 不用 loadConfiguration：读取失败时它只打日志
    private static @NotNull YamlConfiguration read(@NotNull Path file) throws IOException, InvalidConfigurationException {
        val yaml = new YamlConfiguration();
        yaml.load(file.toFile());
        return yaml;
    }

    // 按文件名排序：Path 的自然顺序在 Windows 上不区分大小写
    private static @NotNull List<Path> sortedEntries(@NotNull Path directory) throws IOException {
        try (val stream = Files.list(directory)) {
            return stream.sorted(Comparator.comparing(path -> path.getFileName().toString())).toList();
        }
    }

    // 与目录名只差大小写的模式 id，用于提示
    private static @Nullable String findSimilarModeId(@NotNull String name, @NotNull ModeRegistry modes) {
        for (val mode : modes.all()) {
            if (mode.getId().equalsIgnoreCase(name)) return mode.getId();
        }
        return null;
    }

    // 报错里用的路径：相对插件数据目录，分隔符统一成正斜杠
    private static @NotNull String describe(@NotNull Path path, @NotNull Path directory) {
        val base = directory.getParent();
        val shown = base == null ? path : base.relativize(path);
        return shown.toString().replace('\\', '/');
    }

    // YAML 语法错误的异常没有自己的说明，取原因的说明
    private static @NotNull String describe(@NotNull Exception e) {
        val message = e.getMessage();
        if (message == null || message.equals(String.valueOf(e.getCause()))) {
            val cause = e.getCause();
            return cause == null || cause.getMessage() == null ? e.toString() : cause.getMessage();
        }
        return message;
    }

    /**
     * 一次扫描的结果。
     *
     * @param combinations 组合表
     * @param problems     加载过程中产生的问题
     */
    record LoadResult(@NotNull MapModeCombinationRegistry combinations, @NotNull List<LoadProblem> problems) {
        LoadResult {
            problems = List.copyOf(problems);
        }
    }

    /**
     * 加载过程中的一个问题。
     *
     * @param message 给服主看的描述
     * @param cause   模式代码自身抛出的异常；配置写错时为 null
     */
    record LoadProblem(@NotNull String message, @Nullable Throwable cause) {
    }
}
