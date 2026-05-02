package com.tomato.javaragdemo.model.response;

import java.util.List;

/**
 * 问答接口的出参
 */
public class AskResponse {

    //最终回答
    private String answer;

    //检索命中结果
    private List<SearchHit> hits;

    public String getAnswer() {
        return answer;
    }

    public void setAnswer(String answer) {
        this.answer = answer;
    }

    public List<SearchHit> getHits() {
        return hits;
    }

    public void setHits(List<SearchHit> hits) {
        this.hits = hits;
    }
}
