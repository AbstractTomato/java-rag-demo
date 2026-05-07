package com.tomato.javaragdemo.model.index;


import com.tomato.javaragdemo.model.document.TextChunk;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 本地索引快照
 *
 * 作用:
 * 1.保存chunk列表
 * 2.保存pdf文件状态
 *
 * 启动时优先从这个快照恢复, 而不是每次全量重建
 */
public class IndexSnapshot {

    //所有chunk
    private List<TextChunk> chunks = new ArrayList<>();

    //文件名 -> 文件状态
    private Map<String, PdfFileState> fileStates = new LinkedHashMap<>();

    public List<TextChunk> getChunks() {
        return chunks;
    }

    public void setChunks(List<TextChunk> chunks) {
        this.chunks = chunks;
    }

    public Map<String, PdfFileState> getFileStates() {
        return fileStates;
    }

    public void setFileStates(Map<String, PdfFileState> fileStates) {
        this.fileStates = fileStates;
    }
}
