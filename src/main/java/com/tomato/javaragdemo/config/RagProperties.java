package com.tomato.javaragdemo.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 作用：
 * 1. 把 application.yml 里的 rag.* 配置自动绑定到这个类
 * 2. 后续所有 Service 都通过这个类拿配置，不要写死常量
 *
 * 注解说明：
 * @Component
 *   把当前类交给 Spring 容器管理，后续可以直接注入使用
 *
 * @ConfigurationProperties(prefix = "rag")
 *   表示把配置文件里 rag 开头的配置映射到当前对象
 */

@Component
@ConfigurationProperties(prefix = "rag")
public class RagProperties {
    private int chunkSize;
    private int overlap;
    private int minPageChars;
    private int minChunkChars;

    private double vectorWeight;
    private double keywordWeight;

    private String dataDir;
    private String dashscopeBaseUrl;
    private String modelName;
    private String apiKey;

    private List<String> noisePatterns = new ArrayList<>();
    private List<String> badPagePatterns = new ArrayList<>();

    //主题->来源文件列表
    private Map<String, List<String>> topicSources = new HashMap<>();

    //重要关键词列表, 检索打分时,如果query和chunk同时包含这些词的话,会额外加分
    private List<String> importantTerms = new ArrayList<>();

    //检索模式
    private String retrievalMode;

    //关键词召回数量
    private int keywordTopK;

    //向量召回数量
    private int vectorTopK;

    //最终返回数量
    private int finalTopK;

    //模型名称
    private String embeddingModel;

    //项目启动时是否自动构建向量索引
    private boolean buildVectorIndexOnStartup;



    //getter和setter

    public String getRetrievalMode() {
        return retrievalMode;
    }

    public void setRetrievalMode(String retrievalMode) {
        this.retrievalMode = retrievalMode;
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

    public String getEmbeddingModel() {
        return embeddingModel;
    }

    public void setEmbeddingModel(String embeddingModel) {
        this.embeddingModel = embeddingModel;
    }

    public boolean isBuildVectorIndexOnStartup() {
        return buildVectorIndexOnStartup;
    }

    public void setBuildVectorIndexOnStartup(boolean buildVectorIndexOnStartup) {
        this.buildVectorIndexOnStartup = buildVectorIndexOnStartup;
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

    public double getVectorWeight() {
        return vectorWeight;
    }

    public void setVectorWeight(double vectorWeight) {
        this.vectorWeight = vectorWeight;
    }

    public double getKeywordWeight() {
        return keywordWeight;
    }

    public void setKeywordWeight(double keywordWeight) {
        this.keywordWeight = keywordWeight;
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

    public String getApiKey() {
        return apiKey;
    }

    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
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
}
