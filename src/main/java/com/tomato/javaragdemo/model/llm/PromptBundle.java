package com.tomato.javaragdemo.model.llm;


/**
 * Prompt 包装对象
 *
 * 作用：
 * 1. 把 system prompt 和 user prompt 分开保存
 * 2. 后续 LlmService 调用模型时，直接把这两个字段转成 messages
 */
public class PromptBundle {

    //系统提示词
    private String systemPrompt;

    //用户提示词
    private String userPrompt;

    public String getSystemPrompt() {
        return systemPrompt;
    }

    public void setSystemPrompt(String systemPrompt) {
        this.systemPrompt = systemPrompt;
    }

    public String getUserPrompt() {
        return userPrompt;
    }

    public void setUserPrompt(String userPrompt) {
        this.userPrompt = userPrompt;
    }
}
