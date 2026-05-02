package com.tomato.javaragdemo.util;

import com.tomato.javaragdemo.model.document.TextChunk;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * 文本切分工具类
 *
 * 作用：
 * 1. 清洗原始文本
 * 2. 判断某一行是不是标题
 * 3. 按“标题 + 内容”的方式切段
 * 4. 对超长内容做滑窗切块
 *
 * 说明：
 * 这个类是纯工具类，不依赖 Spring 容器，
 * 所以这里不加 @Component / @Service 注解。
 */
public class TextSplitter {

    /**
     * 每个块的最大长度
     */
    private final int chunkSize;

    /**
     * 相邻块之间的重叠长度
     */
    private final int overlap;

    public TextSplitter(int chunkSize, int overlap) {
        if (chunkSize <= 0) {
            throw new IllegalArgumentException("chunkSize 必须大于 0");
        }
        if (overlap < 0) {
            throw new IllegalArgumentException("overlap 不能小于 0");
        }
        if (overlap >= chunkSize) {
            throw new IllegalArgumentException("overlap 必须小于 chunkSize");
        }
        this.chunkSize = chunkSize;
        this.overlap = overlap;
    }

    /**
     * 清洗文本：
     * 1. 统一换行符
     * 2. 压缩多余空格
     * 3. 压缩多余空行
     */
    public String cleanText(String text) {
        if (text == null || text.isBlank()) {
            return "";
        }

        String result = text.replace("\r\n", "\n").replace("\r", "\n");
        result = result.replaceAll("[ \\t]+", " ");
        result = result.replaceAll("\\n{3,}", "\n\n");
        return result.trim();
    }

    /**
     * 判断一行是否像“标题”
     *
     * 这里基本沿用了你 Python 里的判断规则：
     * - markdown 标题
     * - 第x章/节/部分
     * - 什么是 / 区别 / 原理 / 应用场景 等问答式标题
     * - 很短且不像正文的一行，也可能视为标题
     */
    public boolean isTitleLine(String line) {
        if (line == null) {
            return false;
        }

        line = line.trim();
        if (line.isEmpty()) {
            return false;
        }

        String[] titlePatterns = {
                "^#\\s+.+",
                "^第[一二三四五六七八九十\\d]+[章节部分篇].*",
                "^.+介绍一下.*$",
                "^什么是.+$",
                "^.+有哪些.*$",
                "^.+区别.*$",
                "^.+原理.*$",
                "^.+理解.*$",
                "^说一下.+$",
                "^说说.+$",
                "^.+怎么选.*$",
                "^.+应用场景.*$"
        };

        for (String pattern : titlePatterns) {
            if (Pattern.matches(pattern, line)) {
                return true;
            }
        }

        // 很短的一行，如果又不像正常句子，也把它看成标题
        return line.length() <= 25 && !line.endsWith("。") && !line.endsWith("；");
    }

    /**
     * 标题归一化：
     * 去掉 markdown 的 # 前缀
     */
    public String normalizeTitle(String line) {
        if (line == null) {
            return null;
        }
        return line.trim().replaceFirst("^#+\\s*", "").trim();
    }

    /**
     * 对超长内容做滑窗切块
     *
     * 例如：
     * chunkSize = 300
     * overlap = 80
     *
     * 则：
     * 第一块：0 ~ 300
     * 第二块：220 ~ 520
     * ...
     */
    public List<String> splitLongText(String text) {
        List<String> chunks = new ArrayList<>();
        if (text == null || text.isBlank()) {
            return chunks;
        }

        int start = 0;
        int textLength = text.length();

        while (start < textLength) {
            int end = Math.min(start + chunkSize, textLength);
            String chunk = text.substring(start, end).trim();

            if (!chunk.isEmpty()) {
                chunks.add(chunk);
            }

            if (end == textLength) {
                break;
            }

            start = end - overlap;
        }

        return chunks;
    }

    /**
     * 核心方法：
     * 把一段文本切成多个 TextChunk
     *
     * 逻辑：
     * 1. 先清洗文本
     * 2. 按行遍历
     * 3. 碰到标题就把前一段保存起来
     * 4. 最后对超长段落做二次切块
     */
    public List<TextChunk> splitTextWithTitles(String text) {
        List<TextChunk> result = new ArrayList<>();
        text = cleanText(text);

        if (text.isBlank()) {
            return result;
        }

        String[] rawLines = text.split("\n");
        List<String> lines = new ArrayList<>();

        for (String rawLine : rawLines) {
            if (rawLine != null && !rawLine.trim().isEmpty()) {
                lines.add(rawLine.trim());
            }
        }

        // sections 先存“标题 + 大段正文”
        List<TextChunk> sections = new ArrayList<>();
        String currentTitle = null;
        List<String> currentLines = new ArrayList<>();

        for (String line : lines) {
            if (isTitleLine(line)) {
                // 先把前一段正文保存起来
                if (!currentLines.isEmpty()) {
                    TextChunk section = new TextChunk();
                    section.setTitle(currentTitle);
                    section.setContent(String.join("\n", currentLines).trim());
                    sections.add(section);
                    currentLines.clear();
                }

                // 更新当前标题
                currentTitle = normalizeTitle(line);
            } else {
                currentLines.add(line);
            }
        }

        // 别忘了把最后一段也存进去
        if (!currentLines.isEmpty()) {
            TextChunk section = new TextChunk();
            section.setTitle(currentTitle);
            section.setContent(String.join("\n", currentLines).trim());
            sections.add(section);
        }

        // 对 section 再做一次长度处理
        for (TextChunk section : sections) {
            String title = section.getTitle();
            String content = section.getContent();

            if (content == null || content.isBlank()) {
                continue;
            }

            if (content.length() <= chunkSize) {
                TextChunk finalChunk = new TextChunk();
                finalChunk.setTitle(title);
                finalChunk.setContent(content.trim());
                result.add(finalChunk);
            } else {
                List<String> subChunks = splitLongText(content);
                for (String subChunk : subChunks) {
                    TextChunk finalChunk = new TextChunk();
                    finalChunk.setTitle(title);
                    finalChunk.setContent(subChunk.trim());
                    result.add(finalChunk);
                }
            }
        }

        return result;
    }
}