package com.tomato.javaragdemo.service;

import com.tomato.javaragdemo.config.RagProperties;
import org.springframework.stereotype.Service;

import java.util.regex.Pattern;

/**
 * 文本清洗服务
 *
 * 作用：
 * 1. 去掉页面中的噪声行
 * 2. 判断某一页是否为坏页
 * 3. 判断某个文本块是否为坏块
 *
 * 注解说明：
 * @Service
 *   表示这是业务层组件，交给 Spring 容器管理
 *   后续其他类可以通过构造器注入使用
 */
@Service
public class TextCleanService {

    /**
     * 注入配置类
     *
     * 通过它读取 application.yml 里的：
     * - noise-patterns
     * - bad-page-patterns
     * - min-page-chars
     * - min-chunk-chars
     */
    private final RagProperties ragProperties;

    public TextCleanService(RagProperties ragProperties) {
        this.ragProperties = ragProperties;
    }

    /**
     * 去掉噪声文本
     *
     * 逻辑：
     * 1. 按行切分
     * 2. 每一行都尝试匹配 noisePatterns
     * 3. 命中噪声规则就跳过
     * 4. 最后压缩多余空行
     */
    public String removeNoiseText(String text) {
        if (text == null || text.isBlank()) {
            return "";
        }

        StringBuilder builder = new StringBuilder();
        String[] lines = text.split("\n");

        for (String line : lines) {
            String trimLine = line.trim();

            // 空行先保留，后面统一压缩
            if (trimLine.isEmpty()) {
                builder.append("\n");
                continue;
            }

            boolean skip = false;

            for (String pattern : ragProperties.getNoisePatterns()) {
                if (Pattern.compile(pattern, Pattern.CASE_INSENSITIVE)
                        .matcher(trimLine)
                        .matches()) {
                    skip = true;
                    break;
                }
            }

            if (!skip) {
                builder.append(trimLine).append("\n");
            }
        }

        return builder.toString()
                .replaceAll("\\n{3,}", "\n\n")
                .trim();
    }

    /**
     * 判断是否为坏页
     *
     * 规则：
     * 1. 空页 -> 坏页
     * 2. 字数太少 -> 坏页
     * 3. 命中 badPagePatterns -> 坏页
     */
    public boolean isBadPage(String text) {
        if (text == null || text.isBlank()) {
            return true;
        }

        if (text.trim().length() < ragProperties.getMinPageChars()) {
            return true;
        }

        for (String pattern : ragProperties.getBadPagePatterns()) {
            if (Pattern.compile(pattern, Pattern.CASE_INSENSITIVE)
                    .matcher(text)
                    .find()) {
                return true;
            }
        }

        return false;
    }

    /**
     * 判断是否为坏块
     *
     * 规则：
     * 1. title + content 合起来太短，就视为坏块
     */
    public boolean isBadChunk(String title, String content) {
        String merged = ((title == null ? "" : title) + "\n" + (content == null ? "" : content)).trim();
        return merged.length() < ragProperties.getMinChunkChars();
    }
}