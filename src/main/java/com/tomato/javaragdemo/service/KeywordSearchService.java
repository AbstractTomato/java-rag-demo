package com.tomato.javaragdemo.service;

import com.tomato.javaragdemo.config.RagProperties;
import com.tomato.javaragdemo.model.document.TextChunk;
import com.tomato.javaragdemo.model.response.SearchHit;
import com.tomato.javaragdemo.util.TokenUtils;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * 关键词检索服务
 *
 * 作用：
 * 1. 根据用户问题在 TextChunk 列表中做关键词匹配
 * 2. 对命中结果打分
 * 3. 返回分数最高的 topN 结果
 *
 * @Service
 *   表示当前类是业务层组件，交给 Spring 容器管理
 */
@Service
public class KeywordSearchService {

    /*
    注入配置类
    用于读取importantTerms和keywordWeight等配置
     */
    private final RagProperties ragProperties;

    public KeywordSearchService(RagProperties ragProperties) {
        this.ragProperties = ragProperties;
    }

    public List<SearchHit> search(String question, List<TextChunk> chunks, int topN){
        List<SearchHit> hits = new ArrayList<>();

        if (question == null || question.isBlank() || chunks == null || chunks.isEmpty()){
            return hits;

        }

        List<String> queryTokens = TokenUtils.tokenize(question);

        for (TextChunk chunk : chunks) {
            double score = calculateScore(question, queryTokens, chunk);

            if (score <= 0){
                continue;
            }

            SearchHit hit = new SearchHit();
            hit.setScore(score);
            hit.setTitle(chunk.getTitle());
            hit.setTitle(chunk.getContent());
            hit.setSource(chunk.getSource());
            hit.setPage(chunk.getPage());
            hit.setChunkIndex(chunk.getChunkIndex());
            hit.setTopic(chunk.getTopic());

            hits.add(hit);
        }

        //按照分数倒序排序
        hits.sort(Comparator.comparing(SearchHit::getScore).reversed());

        if (hits.size() > topN){
            return new ArrayList<>(hits.subList(0, topN));
        }

        return hits;
    }

    /*
    计算一个简单的关键词分数
     */
    /**
     * 计算单个文本块的匹配分数
     *
     * 当前是第一版简化规则：
     * 1. query token 命中标题，加高分
     * 2. query token 命中正文，加中等分
     * 3. query 整句命中标题，加额外高分
     * 4. important terms 同时命中 query 和 chunk，加额外分
     */
    private double calculateScore(String question, List<String> queryTokens, TextChunk chunk) {
        double score = 0.0;

        String title = chunk.getTitle() == null ? "" : chunk.getTitle().toLowerCase();
        String content = chunk.getContent() == null ? "" : chunk.getContent().toLowerCase();
        String lowerQuestion = question.toLowerCase();

        // 1. token 命中打分
        for (String token : queryTokens) {
            if (token.length() < 2) {
                continue;
            }

            if (title.contains(token)) {
                score += 8.0;
            }

            if (content.contains(token)) {
                score += 2.0;
            }
        }

        // 2. 整句命中标题，额外高分
        if (!title.isBlank() && title.contains(lowerQuestion)) {
            score += 20.0;
        }

        // 3. 整句命中正文，也给一点额外分
        if (content.contains(lowerQuestion)) {
            score += 8.0;
        }

        // 4. important terms 加权
        List<String> importantTerms = ragProperties.getImportantTerms();
        if (importantTerms != null) {
            for (String term : importantTerms) {
                String lowerTerm = term.toLowerCase();

                if (lowerQuestion.contains(lowerTerm) && title.contains(lowerTerm)) {
                    score += 8.0;
                }

                if (lowerQuestion.contains(lowerTerm) && content.contains(lowerTerm)) {
                    score += 4.0;
                }
            }
        }

        return score;
    }
}
