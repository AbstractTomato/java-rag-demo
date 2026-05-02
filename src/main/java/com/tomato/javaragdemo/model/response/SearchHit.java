package com.tomato.javaragdemo.model.response;
/**
 * 表示一次检索命中的结果
 */
public class SearchHit {

    private Double score;
    private String title;
    private String content;
    private String source;
    private Integer page;
    private Integer chunkIndex;
    private String topic;

    //对应的chunkid
    private String chunkId;

    //关键词检索分数
    private Double keywordScore;

    //向量检索分数
    private Double vectorScore;

    //最终融合分数
    private Double finalScore;

    public SearchHit() {
    }

    public SearchHit(Double score, String title, String content, String source, Integer page, Integer chunkIndex, String topic) {
        this.score = score;
        this.title = title;
        this.content = content;
        this.source = source;
        this.page = page;
        this.chunkIndex = chunkIndex;
        this.topic = topic;
    }

    public String getChunkId() {
        return chunkId;
    }

    public void setChunkId(String chunkId) {
        this.chunkId = chunkId;
    }

    public Double getKeywordScore() {
        return keywordScore;
    }

    public void setKeywordScore(Double keywordScore) {
        this.keywordScore = keywordScore;
    }

    public Double getVectorScore() {
        return vectorScore;
    }

    public void setVectorScore(Double vectorScore) {
        this.vectorScore = vectorScore;
    }

    public Double getFinalScore() {
        return finalScore;
    }

    public void setFinalScore(Double finalScore) {
        this.finalScore = finalScore;
    }

    public Double getScore() {
        return score;
    }

    public void setScore(Double score) {
        this.score = score;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }

    public Integer getPage() {
        return page;
    }

    public void setPage(Integer page) {
        this.page = page;
    }

    public Integer getChunkIndex() {
        return chunkIndex;
    }

    public void setChunkIndex(Integer chunkIndex) {
        this.chunkIndex = chunkIndex;
    }

    public String getTopic() {
        return topic;
    }

    public void setTopic(String topic) {
        this.topic = topic;
    }
}
