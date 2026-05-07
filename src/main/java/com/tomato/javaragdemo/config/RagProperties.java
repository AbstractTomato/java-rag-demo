package com.tomato.javaragdemo.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * RAG 配置类
 */
@Component
@ConfigurationProperties(prefix = "rag")
public class RagProperties {

    private String retrievalMode;

    private int chunkSize;
    private int overlap;
    private int minPageChars;
    private int minChunkChars;

    private int keywordTopK;
    private int vectorTopK;
    private int finalTopK;

    private double keywordWeight;
    private double vectorWeight;

    private String dataDir;
    private String dashscopeBaseUrl;
    private String modelName;
    private String embeddingModel;
    private String apiKey;

    private boolean buildVectorIndexOnStartup;

    private List<String> noisePatterns = new ArrayList<>();
    private List<String> badPagePatterns = new ArrayList<>();
    private List<String> importantTerms = new ArrayList<>();

    /**
     * 主题 -> 来源文件
     */
    private Map<String, List<String>> topicSources = new HashMap<>();

    /**
     * 主题 -> 种子词
     */
    private Map<String, List<String>> topicSeedTerms = new HashMap<>();

    /**
     * 路由配置
     */
    private Router router = new Router();

    /**
     * 本地持久化索引目录
     */
    private String indexDir;

    public String getIndexDir() {
        return indexDir;
    }

    public void setIndexDir(String indexDir) {
        this.indexDir = indexDir;
    }

    public static class Router {
        private int maxTopics = 3;
        private double minTopicScore = 0.12;
        private double lexicalWeight = 0.45;
        private double semanticWeight = 0.55;
        private int maxQueryExpansionTerms = 8;
        private boolean fallbackToGlobal = true;
        private double vectorMinSimilarity = 0.08;
        private int profileTopTerms = 20;
        private List<String> stopWords = new ArrayList<>();

        public int getMaxTopics() {
            return maxTopics;
        }

        public void setMaxTopics(int maxTopics) {
            this.maxTopics = maxTopics;
        }

        public double getMinTopicScore() {
            return minTopicScore;
        }

        public void setMinTopicScore(double minTopicScore) {
            this.minTopicScore = minTopicScore;
        }

        public double getLexicalWeight() {
            return lexicalWeight;
        }

        public void setLexicalWeight(double lexicalWeight) {
            this.lexicalWeight = lexicalWeight;
        }

        public double getSemanticWeight() {
            return semanticWeight;
        }

        public void setSemanticWeight(double semanticWeight) {
            this.semanticWeight = semanticWeight;
        }

        public int getMaxQueryExpansionTerms() {
            return maxQueryExpansionTerms;
        }

        public void setMaxQueryExpansionTerms(int maxQueryExpansionTerms) {
            this.maxQueryExpansionTerms = maxQueryExpansionTerms;
        }

        public boolean isFallbackToGlobal() {
            return fallbackToGlobal;
        }

        public void setFallbackToGlobal(boolean fallbackToGlobal) {
            this.fallbackToGlobal = fallbackToGlobal;
        }

        public double getVectorMinSimilarity() {
            return vectorMinSimilarity;
        }

        public void setVectorMinSimilarity(double vectorMinSimilarity) {
            this.vectorMinSimilarity = vectorMinSimilarity;
        }

        public int getProfileTopTerms() {
            return profileTopTerms;
        }

        public void setProfileTopTerms(int profileTopTerms) {
            this.profileTopTerms = profileTopTerms;
        }

        public List<String> getStopWords() {
            return stopWords;
        }

        public void setStopWords(List<String> stopWords) {
            this.stopWords = stopWords;
        }
    }

    public String getRetrievalMode() {
        return retrievalMode;
    }

    public void setRetrievalMode(String retrievalMode) {
        this.retrievalMode = retrievalMode;
    }

    public int getChunkSize() {
        return chunkSize;
    }

    public void setChunkSize(int chunkSize) {
        this.chunkSize = chunkSize;
    }

    public int getOverlap() {
        return overlap;
    }

    public void setOverlap(int overlap) {
        this.overlap = overlap;
    }

    public int getMinPageChars() {
        return minPageChars;
    }

    public void setMinPageChars(int minPageChars) {
        this.minPageChars = minPageChars;
    }

    public int getMinChunkChars() {
        return minChunkChars;
    }

    public void setMinChunkChars(int minChunkChars) {
        this.minChunkChars = minChunkChars;
    }

    public int getKeywordTopK() {
        return keywordTopK;
    }

    public void setKeywordTopK(int keywordTopK) {
        this.keywordTopK = keywordTopK;
    }

    public int getVectorTopK() {
        return vectorTopK;
    }

    public void setVectorTopK(int vectorTopK) {
        this.vectorTopK = vectorTopK;
    }

    public int getFinalTopK() {
        return finalTopK;
    }

    public void setFinalTopK(int finalTopK) {
        this.finalTopK = finalTopK;
    }

    public double getKeywordWeight() {
        return keywordWeight;
    }

    public void setKeywordWeight(double keywordWeight) {
        this.keywordWeight = keywordWeight;
    }

    public double getVectorWeight() {
        return vectorWeight;
    }

    public void setVectorWeight(double vectorWeight) {
        this.vectorWeight = vectorWeight;
    }

    public String getDataDir() {
        return dataDir;
    }

    public void setDataDir(String dataDir) {
        this.dataDir = dataDir;
    }

    public String getDashscopeBaseUrl() {
        return dashscopeBaseUrl;
    }

    public void setDashscopeBaseUrl(String dashscopeBaseUrl) {
        this.dashscopeBaseUrl = dashscopeBaseUrl;
    }

    public String getModelName() {
        return modelName;
    }

    public void setModelName(String modelName) {
        this.modelName = modelName;
    }

    public String getEmbeddingModel() {
        return embeddingModel;
    }

    public void setEmbeddingModel(String embeddingModel) {
        this.embeddingModel = embeddingModel;
    }

    public String getApiKey() {
        return apiKey;
    }

    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
    }

    public boolean isBuildVectorIndexOnStartup() {
        return buildVectorIndexOnStartup;
    }

    public void setBuildVectorIndexOnStartup(boolean buildVectorIndexOnStartup) {
        this.buildVectorIndexOnStartup = buildVectorIndexOnStartup;
    }

    public List<String> getNoisePatterns() {
        return noisePatterns;
    }

    public void setNoisePatterns(List<String> noisePatterns) {
        this.noisePatterns = noisePatterns;
    }

    public List<String> getBadPagePatterns() {
        return badPagePatterns;
    }

    public void setBadPagePatterns(List<String> badPagePatterns) {
        this.badPagePatterns = badPagePatterns;
    }

    public List<String> getImportantTerms() {
        return importantTerms;
    }

    public void setImportantTerms(List<String> importantTerms) {
        this.importantTerms = importantTerms;
    }

    public Map<String, List<String>> getTopicSources() {
        return topicSources;
    }

    public void setTopicSources(Map<String, List<String>> topicSources) {
        this.topicSources = topicSources;
    }

    public Map<String, List<String>> getTopicSeedTerms() {
        return topicSeedTerms;
    }

    public void setTopicSeedTerms(Map<String, List<String>> topicSeedTerms) {
        this.topicSeedTerms = topicSeedTerms;
    }

    public Router getRouter() {
        return router;
    }

    public void setRouter(Router router) {
        this.router = router;
    }
}