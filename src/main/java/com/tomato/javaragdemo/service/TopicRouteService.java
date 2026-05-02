package com.tomato.javaragdemo.service;

import com.tomato.javaragdemo.config.RagProperties;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * 主题路由服务
 *
 * 作用：
 * 1. 根据来源文件名判断所属主题
 * 2. 后续检索时可以按 topic 进行分组或路由
 *
 * @Service
 *   表示这是业务层组件，交给 Spring 容器管理
 */
@Service
public class TopicRouteService {
    /*
    注入配置类
    用于读取application.yml中的rag.topic-sources配置
     */
    private final RagProperties ragProperties;

    public TopicRouteService(RagProperties ragProperties) {
        this.ragProperties = ragProperties;
    }

    /**
     * 根据文件名识别主题
     *
     * 逻辑：
     * 1. 遍历 topicSources
     * 2. 看当前 source 是否在某个 topic 对应的文件列表里
     * 3. 如果匹配成功，就返回该 topic
     * 4. 如果没有匹配到，就返回 default
     */

    public String detectTopicBySource(String source){
        if (source == null || source.length() == 0){
            return "default";
        }

        Map<String, List<String>> topicSources = ragProperties.getTopicSources();
        if (topicSources == null || topicSources.isEmpty()){
            return "default";
        }

        for (Map.Entry<String, List<String>> entry : topicSources.entrySet()) {
            String topic = entry.getKey();
            List<String> sourceList = entry.getValue();

            if (sourceList == null || sourceList.isEmpty()){
                continue;
            }

            for (String fileName : sourceList) {
                if (source.equalsIgnoreCase(fileName)){
                    return topic;
                }
            }
        }
        return "default";
    }
}
