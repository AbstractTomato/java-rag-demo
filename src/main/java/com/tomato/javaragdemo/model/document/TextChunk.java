package com.tomato.javaragdemo.model.document;

public class TextChunk {
    /**
     * 表示切块后的文本
     */


    /**
     * 块标题
     */
    private String title;

    /**
     * 块内容
     */
    private String content;

    /**
     * 来源文件
     */
    private String source;

    /**
     * 来源页码
     */
    private Integer page;

    /**
     * 当前块序号
     */
    private Integer chunkIndex;

    /**
     * 主题，例如 mysql / spring / java_jvm
     */
    private String topic;

    private String id;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public TextChunk() {
    }

    public TextChunk(String title, String content, String source, Integer page, Integer chunkIndex, String topic) {
        this.title = title;
        this.content = content;
        this.source = source;
        this.page = page;
        this.chunkIndex = chunkIndex;
        this.topic = topic;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }

    public Integer getPage() {
        return page;
    }

    public void setPage(Integer page) {
        this.page = page;
    }

    public Integer getChunkIndex() {
        return chunkIndex;
    }

    public void setChunkIndex(Integer chunkIndex) {
        this.chunkIndex = chunkIndex;
    }

    public String getTopic() {
        return topic;
    }

    public void setTopic(String topic) {
        this.topic = topic;
    }
}
