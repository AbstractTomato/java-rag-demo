package com.tomato.javaragdemo.controller;


import com.tomato.javaragdemo.model.document.PdfPageDocument;
import com.tomato.javaragdemo.model.document.TextChunk;
import com.tomato.javaragdemo.model.llm.PromptBundle;
import com.tomato.javaragdemo.model.response.SearchHit;
import com.tomato.javaragdemo.model.routing.TopicRouteResult;
import com.tomato.javaragdemo.service.*;
import com.tomato.javaragdemo.util.TextSplitter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
public class TestController {

    private final TextCleanService textCleanService;
    private final PdfService pdfService;
    private final ChunkService chunkService;
    private final RetrievalService retrievalService;
    private final PromptService promptService;
    private final QueryRouterService queryRouterService;

    public TestController(TextCleanService textCleanService,
                          PdfService pdfService,
                          ChunkService chunkService,
                          RetrievalService retrievalService,
                          PromptService promptService,
                          QueryRouterService queryRouterService) {
        this.textCleanService = textCleanService;
        this.pdfService = pdfService;
        this.chunkService = chunkService;
        this.retrievalService = retrievalService;
        this.promptService = promptService;
        this.queryRouterService = queryRouterService;
    }

    @GetMapping("/test")
    public String test(){
        return "Spring Boot项目启动成功";
    }

    /*
    测试文本切块功能
     */
    @GetMapping("/split-test")
    public List<TextChunk> splitTest(){
        String text = """
                什么是 HashMap
                HashMap 是 Java 中非常常见的哈希表实现。
                它允许使用 null 键和 null 值。
                
                优点
                查询效率高，底层基于数组 + 链表/红黑树实现。
                
                缺点
                线程不安全，在并发场景下不能直接使用。
                """;

        TextSplitter textSplitter = new TextSplitter(50, 10);
        return textSplitter.splitTextWithTitles(text);
    }

    /*
    测试文本清洗功能
     */
    @GetMapping("/clean-test")
    public Map<String, String> cleanTest() {
        String rawText = """
            大家好，我是某某老师
            公众号：Java学习
            什么是 HashMap
            HashMap 是 Java 中常见的数据结构。
            扫码领取资料
            第 3 页
            """;

        String cleaned = textCleanService.removeNoiseText(rawText);
        return Map.of("cleaned", cleaned);
    }

    /*
     测试坏页判断
     */
    @GetMapping("/bad-page-test")
    public boolean badPageTest(){
        String text = """
                大家好，我是某某老师
                目录
                扫码领取资料
                """;
        String cleanedText = textCleanService.removeNoiseText(text);
        return textCleanService.isBadPage(cleanedText);
    }

    /*
    测试坏块判断
     */
    @GetMapping("/bad-chunk-test")
    public boolean badChunkTest(){
        return textCleanService.isBadChunk("标题", "太短");
    }


    /*
    测试pdf加载
     */
    @GetMapping("/pdf-load-test")
    public List<PdfPageDocument> pdfLoadTest(){
        return pdfService.loadPdfDocuments();
    }

    /*
    测试块生成
     */
    @GetMapping("/chunk-build-test")
    public List<TextChunk> chunkBuildTest(){
        return chunkService.buildChunks(pdfService.loadPdfDocuments());
    }

    /*
    测试 块数量统计接口
     */
    @GetMapping("/chunk-count-test")
    public String chunkCountTest(){
        int pageCount = pdfService.loadPdfDocuments().size();
        int chunkCount = chunkService.buildChunks(pdfService.loadPdfDocuments()).size();

        return "有效页数：" + pageCount + "，生成块数：" + chunkCount;
    }

    /*
    测试关键词检索
    @RequestParam
    表示从 URL 参数中接收 question
    例如：/keyword-search-test?question=什么是HashMap
     */
    @GetMapping("/keyword-search-test")
    public List<SearchHit> keywordSearchTest(@RequestParam("question") String question){
        return retrievalService.retrieve(question);
    }

    @GetMapping("/chunk-cache-count-test")
    public String chunkCacheCountTest(){
        return "缓存块数: " + retrievalService.getCachedChunks().size();
    }

    /*
    测试promt组装
     */
    @GetMapping("/prompt-test")
    public PromptBundle promptTest(@RequestParam("question") String question) {
        return promptService.buildPromptBundle(question, retrievalService.retrieve(question));
    }

    /*
    混合检索测试
     */
    @GetMapping("/hybrid-search-test")
    public List<SearchHit> hybridSearchTest(@RequestParam("question") String question){
        return retrievalService.retrieve(question);
    }

    /*
    查看当前索引状态
     */
    @GetMapping("/index-status-test")
    public String indexStatusTest() {
        return "chunk缓存数：" + retrievalService.getCachedChunkCountWithoutRefresh()
                + "，向量索引数：" + retrievalService.getVectorIndexSizeWithoutRefresh();
    }

    /*
    手动刷新索引
     */
    @PostMapping("/refresh-index-test")
    public String refreshIndexTest(){
        retrievalService.refreshIndex();
        return "索引刷新完成, chunk缓存数: " + retrievalService.getCachedChunks().size()
                + ", 向量索引数: " + retrievalService.getVectorIndexSize();
    }

    @GetMapping("/route-test")
    public TopicRouteResult routeTest(@RequestParam("question") String question) {
        return queryRouterService.route(question);
    }

}
