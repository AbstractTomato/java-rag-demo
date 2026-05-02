package com.tomato.javaragdemo.service;

import com.tomato.javaragdemo.config.RagProperties;
import com.tomato.javaragdemo.config.RestTemplateConfig;
import com.tomato.javaragdemo.model.llm.ChatCompletionRequest;
import com.tomato.javaragdemo.model.llm.ChatCompletionResponse;
import com.tomato.javaragdemo.model.llm.ChatMessage;
import com.tomato.javaragdemo.model.llm.PromptBundle;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.lang.reflect.Array;
import java.util.Arrays;
import java.util.List;

/**
 * 大模型调用服务
 *
 * 作用：
 * 1. 把 PromptBundle 转换成 Chat Completions 的请求体
 * 2. 发 HTTP 请求到阿里云百炼兼容接口
 * 3. 解析返回结果，拿到最终回答
 */

@Service
public class LlmService {

    private final RagProperties ragProperties;
    private final RestTemplate restTemplate;

    public LlmService(RagProperties ragProperties, RestTemplate restTemplate) {
        this.ragProperties = ragProperties;
        this.restTemplate = restTemplate;
    }

    /*
    对外主方法:调用模型生成答案
     */
    public String generate(PromptBundle promptBundle){
        if (promptBundle == null){
            return "Prompt为空, 无法生成答案!";
        }

        String apiKey = ragProperties.getApiKey();
        if (apiKey == null || apiKey.isBlank()){
            throw new RuntimeException("未配置DASHSCOPE_API_KEY，无法调用大模型接口!");
        }

        //1.构造url
        String url = ragProperties.getDashscopeBaseUrl() + "/chat/completions";

        //2.构造messages
        List<ChatMessage> messages = Arrays.asList(
                new ChatMessage("system", promptBundle.getSystemPrompt()),
                new ChatMessage("user", promptBundle.getUserPrompt())
        );

        //3.构造请求体
        ChatCompletionRequest request = new ChatCompletionRequest();
        request.setModel(ragProperties.getModelName());
        request.setMessages(messages);
        request.setTemperature(0.2);

        //构造请求头
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(apiKey);

        HttpEntity<ChatCompletionRequest> entity = new HttpEntity<>(request, headers);

        //5.发送请求
        ResponseEntity<ChatCompletionResponse> responseEntity =
                restTemplate.exchange(
                        url,
                        HttpMethod.POST,
                        entity,
                        ChatCompletionResponse.class
                );

        //解析响应
        ChatCompletionResponse response = responseEntity.getBody();

        if (response == null
                || response.getChoices() == null
                || response.getChoices().isEmpty()
                || response.getChoices().get(0).getMessage() == null){
            throw new RuntimeException("大模型返回为空，无法解析答案。");
        }

        String content = response.getChoices().get(0).getMessage().getContent();

        return content == null ? "" : content.trim();
    }
}
