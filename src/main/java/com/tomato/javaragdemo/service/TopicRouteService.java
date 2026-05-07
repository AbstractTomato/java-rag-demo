package com.tomato.javaragdemo.service;

import com.tomato.javaragdemo.config.RagProperties;
import com.tomato.javaragdemo.util.TokenUtils;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * 文档主题识别服务
 *
 * 规则：
 * 1. 优先走 topic-sources 配置
 * 2. 如果配置里没有，再从文件名自动推断 topic
 */
@Service
public class TopicRouteService {

    private final RagProperties ragProperties;

    public TopicRouteService(RagProperties ragProperties) {
        this.ragProperties = ragProperties;
    }

    public String detectTopicBySource(String source) {
        if (source == null || source.isBlank()) {
            return "default";
        }

        Map<String, List<String>> topicSources = ragProperties.getTopicSources();
        if (topicSources != null && !topicSources.isEmpty()) {
            for (Map.Entry<String, List<String>> entry : topicSources.entrySet()) {
                String topic = entry.getKey();
                List<String> files = entry.getValue();

                if (files == null) {
                    continue;
                }

                for (String fileName : files) {
                    if (source.equalsIgnoreCase(fileName)) {
                        return topic;
                    }
                }
            }
        }

        // 自动从文件名推断 topic
        return TokenUtils.normalizeTopicName(source);
    }
}