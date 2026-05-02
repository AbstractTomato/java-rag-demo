package com.tomato.javaragdemo.util;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 分词工具类
 *
 * 作用：
 * 1. 对中英文文本做最基础的 token 提取
 * 2. 给关键词检索提供统一分词入口
 *
 * 说明：
 * 这里不是专业中文分词器，
 * 只是做一个“够用”的中英文 token 抽取版本。
 */
public class TokenUtils {

    /*
     * 匹配规则：
     * 1. 连续中文
     * 2. 连续英文、数字、下划线、常见符号
     */
    private static final Pattern TOKEN_PATTERN =
            Pattern.compile("[\\u4e00-\\u9fff]+|[a-zA-Z0-9_+\\-#.]+");

    /*
     * 对输入文本做简单的分词
     */
    public static List<String> tokenize(String text) {
        List<String> tokens = new ArrayList<>();
        if (text == null || text.isBlank()) {
            return tokens;
        }

        Matcher matcher = TOKEN_PATTERN.matcher(text.toLowerCase());
        while (matcher.find()) {
            tokens.add(matcher.group().trim());
        }

        return tokens;
    }

    private TokenUtils() {
        //工具类不允许new
    }
}
