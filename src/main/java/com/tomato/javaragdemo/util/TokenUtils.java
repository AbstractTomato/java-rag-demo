package com.tomato.javaragdemo.util;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 文本分词工具
 */
public class TokenUtils {

    private static final Pattern TOKEN_PATTERN =
            Pattern.compile("[\\u4e00-\\u9fff]+|[a-zA-Z0-9_+\\-#.]+");

    private TokenUtils() {
    }

    public static List<String> tokenize(String text) {
        List<String> tokens = new ArrayList<>();

        if (text == null || text.isBlank()) {
            return tokens;
        }

        Matcher matcher = TOKEN_PATTERN.matcher(text.toLowerCase());
        while (matcher.find()) {
            String token = matcher.group().trim();
            if (!token.isEmpty()) {
                tokens.add(token);
            }
        }

        return tokens;
    }

    public static List<String> tokenizeAndFilter(String text, Collection<String> stopWords) {
        List<String> raw = tokenize(text);
        if (raw.isEmpty()) {
            return raw;
        }

        Set<String> stopSet = new HashSet<>();
        if (stopWords != null) {
            for (String s : stopWords) {
                if (s != null && !s.isBlank()) {
                    stopSet.add(s.toLowerCase());
                }
            }
        }

        List<String> result = new ArrayList<>();
        for (String token : raw) {
            if (token.length() <= 1) {
                continue;
            }
            if (stopSet.contains(token)) {
                continue;
            }
            result.add(token);
        }
        return result;
    }

    public static String normalizeTopicName(String value) {
        if (value == null || value.isBlank()) {
            return "default";
        }

        String text = value.toLowerCase()
                .replace(".pdf", "")
                .replaceAll("^[0-9._\\-\\s]+", "")
                .replaceAll("[^a-z0-9\\u4e00-\\u9fff]+", "_")
                .replaceAll("_+", "_")
                .replaceAll("^_+|_+$", "");

        return text.isBlank() ? "default" : text;
    }
}