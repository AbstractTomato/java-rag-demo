package com.tomato.javaragdemo.service;

import com.tomato.javaragdemo.config.RagProperties;
import com.tomato.javaragdemo.model.routing.TopicProfile;
import com.tomato.javaragdemo.model.routing.TopicRouteResult;
import com.tomato.javaragdemo.util.TokenUtils;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * 自动 topic 路由服务
 *
 * 逻辑：
 * 1. 先算词面 topic 分
 * 2. 再算语义 topic 分（query vs topic centroid）
 * 3. 融合得到最终 topic 分
 * 4. 选 top topics
 * 5. 基于 top topics 自动扩展 query
 */
@Service
public class QueryRouterService {

    private final RagProperties ragProperties;
    private final TopicProfileService topicProfileService;
    private final EmbeddingService embeddingService;

    public QueryRouterService(RagProperties ragProperties,
                              TopicProfileService topicProfileService,
                              EmbeddingService embeddingService) {
        this.ragProperties = ragProperties;
        this.topicProfileService = topicProfileService;
        this.embeddingService = embeddingService;
    }

    public TopicRouteResult route(String question) {
        TopicRouteResult result = new TopicRouteResult();
        result.setExpandedQuery(question == null ? "" : question);

        if (question == null || question.isBlank()) {
            return result;
        }

        Collection<TopicProfile> profiles = topicProfileService.getAllProfiles();
        if (profiles == null || profiles.isEmpty()) {
            return result;
        }

        Set<String> stopWords = new HashSet<>(ragProperties.getRouter().getStopWords());
        List<String> questionTokens = TokenUtils.tokenizeAndFilter(question, stopWords);

        double[] queryVector = null;
        try {
            queryVector = embeddingService.embed(question);
        } catch (Exception e) {
            // 路由阶段 embedding 失败时，降级为纯词面路由
        }

        List<Map.Entry<String, Double>> scored = new ArrayList<>();
        Map<String, Double> topicScores = new LinkedHashMap<>();

        for (TopicProfile profile : profiles) {
            double lexicalScore = calcLexicalScore(questionTokens, profile.getKeywords());
            double semanticScore = calcSemanticScore(queryVector, profile.getCentroidVector());

            double finalScore =
                    lexicalScore * ragProperties.getRouter().getLexicalWeight()
                            + semanticScore * ragProperties.getRouter().getSemanticWeight();

            topicScores.put(profile.getTopicName(), finalScore);
            scored.add(Map.entry(profile.getTopicName(), finalScore));
        }

        scored.sort((a, b) -> Double.compare(b.getValue(), a.getValue()));

        List<String> selectedTopics = new ArrayList<>();
        for (Map.Entry<String, Double> entry : scored) {
            if (selectedTopics.size() >= ragProperties.getRouter().getMaxTopics()) {
                break;
            }
            if (entry.getValue() >= ragProperties.getRouter().getMinTopicScore()) {
                selectedTopics.add(entry.getKey());
            }
        }

        result.setSelectedTopics(selectedTopics);
        result.setTopicScores(sortMapDesc(topicScores));
        result.setExpandedQuery(buildExpandedQuery(question, selectedTopics, questionTokens));

        return result;
    }

    private double calcLexicalScore(List<String> questionTokens, List<String> topicKeywords) {
        if (questionTokens == null || questionTokens.isEmpty() || topicKeywords == null || topicKeywords.isEmpty()) {
            return 0.0;
        }

        double score = 0.0;

        for (String q : questionTokens) {
            for (String k : topicKeywords) {
                if (q.equals(k)) {
                    score += 1.0;
                } else if (k.contains(q) || q.contains(k)) {
                    score += 0.6;
                }
            }
        }

        return score / Math.max(1.0, Math.min(questionTokens.size(), 5));
    }

    private double calcSemanticScore(double[] queryVector, double[] centroidVector) {
        if (queryVector == null || centroidVector == null) {
            return 0.0;
        }
        return Math.max(0.0, cosineSimilarity(queryVector, centroidVector));
    }

    private String buildExpandedQuery(String question,
                                      List<String> selectedTopics,
                                      List<String> questionTokens) {
        if (selectedTopics == null || selectedTopics.isEmpty()) {
            return question;
        }

        Set<String> existing = new HashSet<>(questionTokens);
        StringBuilder builder = new StringBuilder(question);

        int appended = 0;
        for (String topic : selectedTopics) {
            TopicProfile profile = topicProfileService.getProfile(topic);
            if (profile == null || profile.getKeywords() == null) {
                continue;
            }

            for (String keyword : profile.getKeywords()) {
                if (appended >= ragProperties.getRouter().getMaxQueryExpansionTerms()) {
                    break;
                }
                if (keyword == null || keyword.isBlank()) {
                    continue;
                }
                if (existing.contains(keyword)) {
                    continue;
                }

                builder.append(" ").append(keyword);
                existing.add(keyword);
                appended++;
            }

            if (appended >= ragProperties.getRouter().getMaxQueryExpansionTerms()) {
                break;
            }
        }

        return builder.toString();
    }

    private Map<String, Double> sortMapDesc(Map<String, Double> input) {
        List<Map.Entry<String, Double>> entries = new ArrayList<>(input.entrySet());
        entries.sort((a, b) -> Double.compare(b.getValue(), a.getValue()));

        Map<String, Double> result = new LinkedHashMap<>();
        for (Map.Entry<String, Double> entry : entries) {
            result.put(entry.getKey(), entry.getValue());
        }
        return result;
    }

    private double cosineSimilarity(double[] a, double[] b) {
        if (a == null || b == null || a.length == 0 || b.length == 0 || a.length != b.length) {
            return 0.0;
        }

        double dot = 0.0;
        double normA = 0.0;
        double normB = 0.0;

        for (int i = 0; i < a.length; i++) {
            dot += a[i] * b[i];
            normA += a[i] * a[i];
            normB += b[i] * b[i];
        }

        if (normA == 0.0 || normB == 0.0) {
            return 0.0;
        }

        return dot / (Math.sqrt(normA) * Math.sqrt(normB));
    }
}