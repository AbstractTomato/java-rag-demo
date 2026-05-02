package com.tomato.javaragdemo.model.llm;


import java.util.List;

/**
 * Embedding 返回体
 * 这里只保留当前项目需要的最小字段
 */
public class EmbeddingResponse {

    private List<DataItem> data;

    public List<DataItem> getData() {
        return data;
    }

    public void setData(List<DataItem> data) {
        this.data = data;
    }

    public static class DataItem{
        //向量结果
        private List<Double> embedding;

        public List<Double> getEmbedding() {
            return embedding;
        }

        public void setEmbedding(List<Double> embedding) {
            this.embedding = embedding;
        }
    }
}
