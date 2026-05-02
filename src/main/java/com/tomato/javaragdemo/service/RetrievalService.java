package com.tomato.javaragdemo.service;

import com.tomato.javaragdemo.model.document.PdfPageDocument;
import com.tomato.javaragdemo.model.document.TextChunk;
import com.tomato.javaragdemo.model.response.SearchHit;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * 检索总服务
 *
 * 作用：
 * 1. 串联 PDF 加载、切块、关键词检索
 * 2. 作为 RagService 的统一检索入口
 *
 * 当前阶段说明：
 * 这一版只做“关键词检索”
 * 后面第七阶段 / 第八阶段再接向量检索和融合检索
 */
@Service
public class RetrievalService {

    private final PdfService pdfService;
    private final ChunkService chunkService;
    private final KeywordSearchService keywordSearchService;

    /*
    缓存文本块
    避免每次请求都重新读取pdf,重新切块
     */
    private List<TextChunk> cachedChunks = new ArrayList<>();

    public RetrievalService(PdfService pdfService,
                            ChunkService chunkService,
                            KeywordSearchService keywordSearchService){
        this.pdfService = pdfService;
        this.chunkService = chunkService;
        this.keywordSearchService = keywordSearchService;
    }

    /**
     * 检索主方法
     * @param question 用户问题
     * @return 命中结果
     */
    public List<SearchHit> retrieve(String question){
        ensureChunksLoaded();
        return keywordSearchService.search(question, cachedChunks, 5);
    }

    /*
    对外提供一个方法
    用于查看当前缓存中的全部文本块
     */
    public List<TextChunk> getCachedChunks(){
        ensureChunksLoaded();
        return cachedChunks;
    }

    /*
    强制刷新缓存
    当后面替换data目录里面的pdf后,可以手动调用这个方法重新加载
     */
    public void refreshIndex(){
        List<PdfPageDocument> documents = pdfService.loadPdfDocuments();
        this.cachedChunks = chunkService.buildChunks(documents);
    }

    /*
    如果缓存为空,自动加载
     */
    private void ensureChunksLoaded() {
        if (cachedChunks == null || cachedChunks.isEmpty()){
            refreshIndex();
        }
    }
}
