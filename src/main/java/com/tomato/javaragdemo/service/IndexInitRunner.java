package com.tomato.javaragdemo.service;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * 应用启动后自动同步索引
 *
 * 作用：
 * 1. 启动时自动执行一次 refreshIndex()
 * 2. 让项目进入可查询状态
 * 3. 输出关键状态，便于排查：
 *    - chunk 数量
 *    - Lucene 向量索引数量
 */
@Component
public class IndexInitRunner implements ApplicationRunner {

    private final RetrievalService retrievalService;

    public IndexInitRunner(RetrievalService retrievalService) {
        this.retrievalService = retrievalService;
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            System.out.println("开始初始化检索索引...");
            retrievalService.refreshIndex();

            System.out.println("索引同步完成，chunk 数量："
                    + retrievalService.getCachedChunks().size());

            System.out.println("Lucene 向量索引数量："
                    + retrievalService.getVectorIndexSize());

        } catch (Exception e) {
            System.err.println("启动时索引初始化失败：" + e.getMessage());
            e.printStackTrace();
            throw e;
        }
    }
}