package com.tomato.javaragdemo.model.llm;


import org.apache.logging.log4j.message.Message;


import java.util.List;

/**
 * Chat Completions 返回体
 *
 * 这里只保留当前项目需要的最小字段
 */
public class ChatCompletionResponse {

    private List<Choice> choices;

    public List<Choice> getChoices(){
        return choices;
    }

    public void setChoices(List<Choice> choices){
        this.choices = choices;
    }

    public static class Choice{
        private Message message;

        public Message getMessage() {
            return message;
        }

        public void setMessage(Message message) {
            this.message = message;
        }
    }


    public static class Message{
        public String role;
        public String content;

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
}
