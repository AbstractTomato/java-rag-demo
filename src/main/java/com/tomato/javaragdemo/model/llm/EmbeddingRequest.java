package com.tomato.javaragdemo.model.llm;


/**
 * Embedding 请求体
 *
 * 对应OpenAI 兼容 embeddings 接口请求结构
 */
public class EmbeddingRequest {

    //模型名
    private String model;

    //输入文本
    //这里先用单条文本
    private String input;

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public String getInput() {
        return input;
    }

    public void setInput(String input) {
        this.input = input;
    }
}
