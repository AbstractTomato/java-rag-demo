package com.tomato.javaragdemo.service;

import com.tomato.javaragdemo.model.llm.PromptBundle;
import com.tomato.javaragdemo.model.response.AskResponse;
import com.tomato.javaragdemo.model.response.SearchHit;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 总业务服务：
 * 负责把“检索 + prompt + LLM 调用”串起来
 */
@Service
public class RagService {

    private final RetrievalService retrievalService;
    private final PromptService promptService;
    private final LlmService llmService;

    public RagService(RetrievalService retrievalService,
                      PromptService promptService,
                      LlmService llmService) {
        this.retrievalService = retrievalService;
        this.promptService = promptService;
        this.llmService = llmService;
    }

    public AskResponse ask(String question) {
        //1.检索
        List<SearchHit> hits = retrievalService.retrieve(question);
        //2.组装prompt
        PromptBundle promptBundle = promptService.buildPromptBundle(question, hits);
        //3.调用模型
        String answer = llmService.generate(promptBundle);

        //返回结果
        AskResponse response = new AskResponse();
        response.setAnswer(answer);
        response.setHits(hits);
        return response;
    }

}
