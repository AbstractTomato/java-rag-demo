package com.tomato.javaragdemo.service;


import com.sun.net.httpserver.Headers;
import com.tomato.javaragdemo.config.RagProperties;
import com.tomato.javaragdemo.model.llm.EmbeddingRequest;
import com.tomato.javaragdemo.model.llm.EmbeddingResponse;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.List;

/**
 * 向量生成服务
 *
 * 作用:
 * 1.调用embedding接口生成文本向量
 * 2.给向量检索服务提供统一入口
 */
@Service
public class EmbeddingService {

    private final RagProperties ragProperties;
    private final RestTemplate restTemplate;

    public EmbeddingService(RagProperties ragProperties, RestTemplate restTemplate) {
        this.ragProperties = ragProperties;
        this.restTemplate = restTemplate;
    }

    /**
     *  对输入文本生成向量
     */
    public double[] embed(String text){
        if(text == null || text.isBlank()){
            throw new RuntimeException("待向量化文本不能为空");
        }

        String apiKey = ragProperties.getApiKey();
        if (apiKey == null || apiKey.isBlank()){
            throw new RuntimeException("未配置 DASHSCOPE_API_KEY，无法调用 embedding 接口");
        }

        String url = ragProperties.getDashscopeBaseUrl() + "/embeddings";

        EmbeddingRequest request = new EmbeddingRequest();
        request.setModel(ragProperties.getEmbeddingModel());
        request.setInput(text);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(apiKey);

        HttpEntity<EmbeddingRequest> entity = new HttpEntity<>(request, headers);

        ResponseEntity<EmbeddingResponse> responseEntity =
                restTemplate.exchange(
                        url,
                        HttpMethod.POST,
                        entity,
                        EmbeddingResponse.class
                );

        EmbeddingResponse response = responseEntity.getBody();
        if (response == null || response.getData() == null || response.getData().isEmpty()){
            throw new RuntimeException("embedding 接口返回为空");
        }

        List<Double> vector = response.getData().get(0).getEmbedding();
        if (vector == null || vector.isEmpty()){
            throw new RuntimeException("embedding 接口返回为空");
        }

        double[] result = new double[vector.size()];
        for (int i = 0; i < result.length; i++) {
            result[i] = vector.get(i);
        }

        return result;
    }
}
