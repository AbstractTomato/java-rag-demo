package com.tomato.javaragdemo.service;

import com.tomato.javaragdemo.config.RagProperties;
import com.tomato.javaragdemo.model.document.TextChunk;
import com.tomato.javaragdemo.model.response.SearchHit;
import com.tomato.javaragdemo.util.TokenUtils;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * 通用关键词检索服务（配置驱动版）
 *
 * 设计目标：
 * 1. 不再写死“线程池 / springboot / hashmap”这类少量领域规则
 * 2. 通过问题本身自动提取短语和 token
 * 3. 配合 application.yml 中的 important-terms 与 router.stop-words 工作
 * 4. 适配未来新增主题，而不是只对当前少数主题有效
 */
@Service
public class KeywordSearchService {

    private final RagProperties ragProperties;

    public KeywordSearchService(RagProperties ragProperties) {
        this.ragProperties = ragProperties;
    }

    /**
     * 关键词检索主方法
     */
    public List<SearchHit> search(String question, List<TextChunk> chunks, int topN) {
        List<SearchHit> hits = new ArrayList<>();

        if (question == null || question.isBlank() || chunks == null || chunks.isEmpty()) {
            return hits;
        }

        for (TextChunk chunk : chunks) {
            double score = calculateScore(question, chunk);

            if (score <= 0.0) {
                continue;
            }

            SearchHit hit = new SearchHit();
            hit.setChunkId(chunk.getId());
            hit.setKeywordScore(score);
            hit.setScore(score);

            hit.setTitle(chunk.getTitle());
            hit.setContent(chunk.getContent());
            hit.setSource(chunk.getSource());
            hit.setPage(chunk.getPage());
            hit.setChunkIndex(chunk.getChunkIndex());
            hit.setTopic(chunk.getTopic());

            hits.add(hit);
        }

        hits.sort(Comparator.comparing(SearchHit::getKeywordScore).reversed());

        if (hits.size() > topN) {
            return new ArrayList<>(hits.subList(0, topN));
        }

        return hits;
    }

    /**
     * 核心打分逻辑
     *
     * 评分思路：
     * 1. 原问题整体短语命中（最高权重）
     * 2. 自动提取的 n-gram 短语命中
     * 3. token 重叠命中
     * 4. important terms 命中
     * 5. 标题型问法（什么是/原理/介绍/区别）额外加分
     */
    private double calculateScore(String question, TextChunk chunk) {
        String q = question == null ? "" : question.trim();
        String title = chunk.getTitle() == null ? "" : chunk.getTitle().trim();
        String content = chunk.getContent() == null ? "" : chunk.getContent().trim();

        if (q.isBlank() || (title.isBlank() && content.isBlank())) {
            return 0.0;
        }

        String qNorm = normalize(q);
        String titleNorm = normalize(title);
        String contentNorm = normalize(content);

        Set<String> stopWords = new HashSet<>(ragProperties.getRouter().getStopWords());

        List<String> queryTokens = TokenUtils.tokenizeAndFilter(q, stopWords);
        List<String> titleTokens = TokenUtils.tokenizeAndFilter(title, stopWords);
        List<String> contentTokens = TokenUtils.tokenizeAndFilter(content, stopWords);

        Set<String> titleTokenSet = new HashSet<>(titleTokens);
        Set<String> contentTokenSet = new HashSet<>(contentTokens);

        double score = 0.0;

        // 1. 原问题整体短语命中
        if (!qNorm.isEmpty()) {
            if (titleNorm.contains(qNorm)) {
                score += 40.0;
            }
            if (contentNorm.contains(qNorm)) {
                score += 18.0;
            }
        }

        // 2. 自动抽取 3-gram / 2-gram / 长 token 短语
        List<String> keyPhrases = extractDynamicKeyPhrases(q, queryTokens, stopWords);

        for (String phrase : keyPhrases) {
            String pNorm = normalize(phrase);
            if (pNorm.isEmpty()) {
                continue;
            }

            if (titleNorm.contains(pNorm)) {
                score += 16.0;
            }
            if (contentNorm.contains(pNorm)) {
                score += 8.0;
            }
        }

        // 3. token 重叠
        for (String token : queryTokens) {
            if (token.length() <= 1) {
                continue;
            }

            if (titleTokenSet.contains(token)) {
                score += 6.0;
            }

            if (contentTokenSet.contains(token)) {
                score += 2.5;
            }
        }

        // 4. important terms 加分（配置驱动）
        List<String> importantTerms = ragProperties.getImportantTerms();
        if (importantTerms != null && !importantTerms.isEmpty()) {
            List<String> sortedTerms = new ArrayList<>(importantTerms);
            sortedTerms.sort((a, b) -> Integer.compare(
                    normalize(b).length(),
                    normalize(a).length()
            ));

            for (String term : sortedTerms) {
                if (term == null || term.isBlank()) {
                    continue;
                }

                String termNorm = normalize(term);
                if (termNorm.isEmpty()) {
                    continue;
                }

                if (qNorm.contains(termNorm) && titleNorm.contains(termNorm)) {
                    score += 8.0;
                }

                if (qNorm.contains(termNorm) && contentNorm.contains(termNorm)) {
                    score += 4.0;
                }
            }
        }

        // 5. 问法类标题加分
        if (containsQuestionIntent(q)) {
            if (containsQuestionIntent(title)) {
                score += 5.0;
            }
        }

        // 6. 命中多个 query token，给一点稳定分
        int overlapCount = countTokenOverlap(queryTokens, titleTokenSet, contentTokenSet);
        if (overlapCount >= 2) {
            score += overlapCount * 1.5;
        }

        return score;
    }

    /**
     * 自动从问题中提取动态关键词短语
     *
     * 规则：
     * 1. 保留原问题中长度较长的 token
     * 2. 自动生成 3-gram / 2-gram
     * 3. 去重后返回
     */
    private List<String> extractDynamicKeyPhrases(String question,
                                                  List<String> queryTokens,
                                                  Set<String> stopWords) {
        LinkedHashSet<String> phrases = new LinkedHashSet<>();

        if (question != null && !question.isBlank()) {
            String trimmed = question.trim();
            if (trimmed.length() >= 3) {
                phrases.add(trimmed);
            }
        }

        // 单个较长 token
        for (String token : queryTokens) {
            if (token.length() >= 3 && !stopWords.contains(token)) {
                phrases.add(token);
            }
        }

        // 3-gram
        for (int i = 0; i <= queryTokens.size() - 3; i++) {
            String phrase = queryTokens.get(i) + queryTokens.get(i + 1) + queryTokens.get(i + 2);
            if (phrase.length() >= 4) {
                phrases.add(phrase);
            }
        }

        // 2-gram
        for (int i = 0; i <= queryTokens.size() - 2; i++) {
            String phrase = queryTokens.get(i) + queryTokens.get(i + 1);
            if (phrase.length() >= 4) {
                phrases.add(phrase);
            }
        }

        return new ArrayList<>(phrases);
    }

    /**
     * 计算 query token 与 title/content 的重叠数量
     */
    private int countTokenOverlap(List<String> queryTokens,
                                  Set<String> titleTokenSet,
                                  Set<String> contentTokenSet) {
        int count = 0;

        for (String token : queryTokens) {
            if (token.length() <= 1) {
                continue;
            }

            if (titleTokenSet.contains(token) || contentTokenSet.contains(token)) {
                count++;
            }
        }

        return count;
    }

    /**
     * 是否包含“问法型”表达
     */
    private boolean containsQuestionIntent(String text) {
        if (text == null || text.isBlank()) {
            return false;
        }

        String t = text.toLowerCase();
        return t.contains("什么是")
                || t.contains("介绍")
                || t.contains("原理")
                || t.contains("区别")
                || t.contains("为什么")
                || t.contains("如何")
                || t.contains("怎么")
                || t.contains("有哪些")
                || t.contains("详解")
                || t.contains("理解")
                || t.contains("说一下")
                || t.contains("说说");
    }

    /**
     * 归一化：
     * 去空白、去常见标点、统一小写
     */
    private String normalize(String text) {
        if (text == null) {
            return "";
        }
        return text.toLowerCase()
                .replaceAll("[\\s，。？！、,:：；;()（）\\[\\]{}\"'`<>《》【】/\\\\]", "");
    }
}