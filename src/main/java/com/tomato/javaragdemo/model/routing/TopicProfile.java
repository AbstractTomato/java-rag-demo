package com.tomato.javaragdemo.model.routing;

import java.util.ArrayList;
import java.util.List;

/**
 * 主题画像
 */
public class TopicProfile {

    private String topicName;
    private int chunkCount;
    private List<String> keywords = new ArrayList<>();
    private double[] centroidVector;

    public String getTopicName() {
        return topicName;
    }

    public void setTopicName(String topicName) {
        this.topicName = topicName;
    }

    public int getChunkCount() {
        return chunkCount;
    }

    public void setChunkCount(int chunkCount) {
        this.chunkCount = chunkCount;
    }

    public List<String> getKeywords() {
        return keywords;
    }

    public void setKeywords(List<String> keywords) {
        this.keywords = keywords;
    }

    public double[] getCentroidVector() {
        return centroidVector;
    }

    public void setCentroidVector(double[] centroidVector) {
        this.centroidVector = centroidVector;
    }
}