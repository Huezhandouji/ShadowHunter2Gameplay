package com.moth.shadowHunter2Gameplay.mode;

import org.jetbrains.annotations.Nullable;

import java.util.regex.Pattern;

/**
 * 模式 id 与组合名称的拼写规则：只允许小写字母、数字、下划线与连字符，区分大小写。
 */
public final class CombinationIds {

    // 名称允许的字符
    public static final String SEGMENT_REGEX = "[a-z0-9_-]+";

    private static final Pattern SEGMENT = Pattern.compile(SEGMENT_REGEX);

    private CombinationIds() {
    }

    /**
     * 判断一个名称是否合法，可用作模式 id 或组合名称。
     *
     * @param segment 名称
     * @return 合法返回 true
     */
    public static boolean isValidSegment(@Nullable String segment) {
        return segment != null && SEGMENT.matcher(segment).matches();
    }
}
