package com.tomato.javaragdemo.service;

import com.tomato.javaragdemo.config.RagProperties;
import com.tomato.javaragdemo.model.document.PdfPageDocument;
import com.tomato.javaragdemo.model.document.TextChunk;
import com.tomato.javaragdemo.util.TextSplitter;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * 负责把“页文档”转换成“文本块”
 */
@Service
public class ChunkService {
    private final RagProperties ragProperties;
    private final TextCleanService textCleanService;
    private final TopicRouteService topicRouteService;

    public ChunkService(RagProperties ragProperties, TextCleanService textCleanService, TopicRouteService topicRouteService) {
        this.ragProperties = ragProperties;
        this.textCleanService = textCleanService;
        this.topicRouteService = topicRouteService;
    }

    public List<TextChunk> buildChunks(List<PdfPageDocument> documents){
        List<TextChunk> result = new ArrayList<>();

        if (documents == null || documents.isEmpty()) {
            return result;
        }

        TextSplitter splitter = new TextSplitter(
                ragProperties.getChunkSize(),
                ragProperties.getOverlap()
        );

        for (PdfPageDocument document : documents) {

            if (document == null || document.getText() == null || document.getText().isBlank()) {
                continue;
            }

            //根据来源文件名识别topic
            String topic = topicRouteService.detectTopicBySource(document.getSource());

            //调用TextSplitter 把这一页切成多个块
            List<TextChunk> sections = splitter.splitTextWithTitles(document.getText());

            //给每个块补齐metadata
            for (int i = 0; i < sections.size(); i++) {
                TextChunk section = sections.get(i);

                String title = section.getTitle();
                String content = section.getContent();

                //坏块直接跳过
                if (textCleanService.isBadChunk(title, content)){
                    continue;
                }

                TextChunk finalChunk = new TextChunk();
                finalChunk.setTitle(title);
                finalChunk.setContent(content);
                finalChunk.setSource(document.getSource());
                finalChunk.setPage(document.getPage());
                finalChunk.setChunkIndex(i);
                finalChunk.setTopic(topic);
                finalChunk.setId(buildChunkId(document.getSource(), document.getPage(), i));

                result.add(finalChunk);
            }
        }

        return result;
    }

    /**
     * 构造chunk唯一id
     *
     * 规则:
     * source + page + chunkIndex
     */
    private String buildChunkId(String source, Integer page, int chunkIndex){
        source = source == null ? "unknow" : source;
        page = page == null ? -1 : page;

        return source + "::" + page + "::" + chunkIndex;
    }

}
