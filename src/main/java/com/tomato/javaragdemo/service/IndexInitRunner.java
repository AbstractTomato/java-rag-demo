package com.tomato.javaragdemo.service;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
public class IndexInitRunner implements ApplicationRunner {
    public final PdfService pdfService;
    public final ChunkService chunkService;
    private final RetrievalService retrievalService;

    public IndexInitRunner(PdfService pdfService, ChunkService chunkService, RetrievalService retrievalService) {
        this.pdfService = pdfService;
        this.chunkService = chunkService;
        this.retrievalService = retrievalService;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        // 这里启动时做：
        // 1. 读 PDF
        // 2. 切块
        // 3. 建关键词索引
        // 4. 如果有向量库，再建向量索引
    }
}
