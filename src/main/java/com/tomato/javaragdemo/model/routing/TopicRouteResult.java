package com.tomato.javaragdemo.model.routing;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 查询路由结果
 */
public class TopicRouteResult {

    private List<String> selectedTopics = new ArrayList<>();
    private String expandedQuery;
    private Map<String, Double> topicScores = new LinkedHashMap<>();

    public List<String> getSelectedTopics() {
        return selectedTopics;
    }

    public void setSelectedTopics(List<String> selectedTopics) {
        this.selectedTopics = selectedTopics;
    }

    public String getExpandedQuery() {
        return expandedQuery;
    }

    public void setExpandedQuery(String expandedQuery) {
        this.expandedQuery = expandedQuery;
    }

    public Map<String, Double> getTopicScores() {
        return topicScores;
    }

    public void setTopicScores(Map<String, Double> topicScores) {
        this.topicScores = topicScores;
    }
}