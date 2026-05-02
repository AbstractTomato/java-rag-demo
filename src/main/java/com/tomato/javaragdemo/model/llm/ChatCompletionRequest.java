package com.tomato.javaragdemo.model.llm;

import java.io.PipedReader;
import java.util.List;
import java.util.PrimitiveIterator;

/**
 * Chat Completions 请求体
 */
public class ChatCompletionRequest {

    //模型名
    private String model;

    //消息数组
    private List<ChatMessage> messages;

    //温度参数
    private double temperature;

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public List<ChatMessage> getMessages() {
        return messages;
    }

    public void setMessages(List<ChatMessage> messages) {
        this.messages = messages;
    }

    public double getTemperature() {
        return temperature;
    }

    public void setTemperature(double temperature) {
        this.temperature = temperature;
    }
}
