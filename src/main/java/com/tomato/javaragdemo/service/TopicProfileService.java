package com.tomato.javaragdemo.service;

import com.tomato.javaragdemo.config.RagProperties;
import com.tomato.javaragdemo.model.document.TextChunk;
import com.tomato.javaragdemo.model.routing.TopicProfile;
import com.tomato.javaragdemo.util.TokenUtils;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 主题画像构建服务
 *
 * 作用：
 * 1. 对每个 topic 自动生成画像
 * 2. 画像包括：chunk 数量、关键词、向量中心
 * 3. 后续 QueryRouterService 用它来自动路由
 */
@Service
public class TopicProfileService {

    private final RagProperties ragProperties;
    private final VectorSearchService vectorSearchService;

    /**
     * topic -> profile
     */
    private final Map<String, TopicProfile> profiles = new LinkedHashMap<>();

    public TopicProfileService(RagProperties ragProperties,
                               VectorSearchService vectorSearchService) {
        this.ragProperties = ragProperties;
        this.vectorSearchService = vectorSearchService;
    }

    public void rebuildProfiles(List<TextChunk> chunks) {
        profiles.clear();

        if (chunks == null || chunks.isEmpty()) {
            return;
        }

        Map<String, List<TextChunk>> grouped = chunks.stream()
                .filter(Objects::nonNull)
                .filter(c -> c.getTopic() != null && !c.getTopic().isBlank())
                .collect(Collectors.groupingBy(TextChunk::getTopic, LinkedHashMap::new, Collectors.toList()));

        Set<String> stopWords = new HashSet<>(ragProperties.getRouter().getStopWords());

        for (Map.Entry<String, List<TextChunk>> entry : grouped.entrySet()) {
            String topic = entry.getKey();
            List<TextChunk> topicChunks = entry.getValue();

            Map<String, Double> termWeights = new HashMap<>();

            // 1. 先把配置里的 seed terms 加进去
            List<String> seedTerms = ragProperties.getTopicSeedTerms().getOrDefault(topic, Collections.emptyList());
            for (String term : seedTerms) {
                if (term != null && !term.isBlank()) {
                    termWeights.merge(term.toLowerCase(), 8.0, Double::sum);
                }
            }

            // 2. 从 chunk 标题和内容自动抽关键词
            for (TextChunk chunk : topicChunks) {
                List<String> titleTokens = TokenUtils.tokenizeAndFilter(chunk.getTitle(), stopWords);
                for (String token : titleTokens) {
                    termWeights.merge(token, 3.0, Double::sum);
                }

                List<String> contentTokens = TokenUtils.tokenizeAndFilter(chunk.getContent(), stopWords);
                for (String token : contentTokens) {
                    termWeights.merge(token, 1.0, Double::sum);
                }
            }

            // 3. 取 top N 关键词
            List<String> topTerms = termWeights.entrySet().stream()
                    .sorted((a, b) -> Double.compare(b.getValue(), a.getValue()))
                    .limit(ragProperties.getRouter().getProfileTopTerms())
                    .map(Map.Entry::getKey)
                    .collect(Collectors.toList());

            // 4. 计算 topic centroid
            double[] centroid = buildCentroid(topicChunks);

            TopicProfile profile = new TopicProfile();
            profile.setTopicName(topic);
            profile.setChunkCount(topicChunks.size());
            profile.setKeywords(topTerms);
            profile.setCentroidVector(centroid);

            profiles.put(topic, profile);
        }
    }

    public Collection<TopicProfile> getAllProfiles() {
        return profiles.values();
    }

    public TopicProfile getProfile(String topic) {
        return profiles.get(topic);
    }

    public int getProfileCount() {
        return profiles.size();
    }

    private double[] buildCentroid(List<TextChunk> topicChunks) {
        List<double[]> vectors = new ArrayList<>();

        for (TextChunk chunk : topicChunks) {
            if (chunk.getId() == null) {
                continue;
            }

            double[] vector = vectorSearchService.getVector(chunk.getId());
            if (vector != null && vector.length > 0) {
                vectors.add(vector);
            }
        }

        if (vectors.isEmpty()) {
            return null;
        }

        int dim = vectors.get(0).length;
        double[] centroid = new double[dim];

        for (double[] v : vectors) {
            for (int i = 0; i < dim; i++) {
                centroid[i] += v[i];
            }
        }

        for (int i = 0; i < dim; i++) {
            centroid[i] /= vectors.size();
        }

        return centroid;
    }
}