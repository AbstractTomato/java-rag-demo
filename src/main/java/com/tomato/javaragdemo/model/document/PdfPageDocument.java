package com.tomato.javaragdemo.model.document;

/**
 * 标识pdf一页的内容
 */
public class PdfPageDocument {
    //来源文件名
    private String source;

    //第几页
    private Integer page;

    //页文本
    private String text;

    public PdfPageDocument() {
    }

    public PdfPageDocument(String source, Integer page, String text) {
        this.source = source;
        this.page = page;
        this.text = text;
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

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }
}
