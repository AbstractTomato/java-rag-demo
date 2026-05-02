package com.tomato.javaragdemo.model.llm;

/**
 * Chat Completions 的消息对象
 *
 * role:
 * - system
 * - user
 * - assistant
 */
public class ChatMessage {
    private String role;
    private String content;

    public ChatMessage(){
    }

    public ChatMessage(String role, String content){
        this.role = role;
        this.content = content;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }
}
