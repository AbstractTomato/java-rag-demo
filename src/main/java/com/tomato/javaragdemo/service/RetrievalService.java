package com.tomato.javaragdemo.service;

import com.tomato.javaragdemo.config.RagProperties;
import com.tomato.javaragdemo.model.document.PdfPageDocument;
import com.tomato.javaragdemo.model.document.TextChunk;
import com.tomato.javaragdemo.model.index.IndexSnapshot;
import com.tomato.javaragdemo.model.index.PdfFileState;
import com.tomato.javaragdemo.model.response.SearchHit;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.File;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 检索总服务
 *
 * 这版完整匹配：
 * 1. Lucene KNN 真正向量索引
 * 2. raw vector sidecar cache
 * 3. chunk 快照持久化
 * 4. 增量更新 PDF / chunk / 向量索引
 */
@Service
@Slf4j
public class RetrievalService {

    private final PdfService pdfService;
    private final ChunkService chunkService;
    private final KeywordSearchService keywordSearchService;
    private final RagProperties ragProperties;
    private final VectorSearchService vectorSearchService;
    private final IndexStorageService indexStorageService;

    /**
     * 缓存文本块
     */
    private List<TextChunk> cachedChunks = new ArrayList<>();

    public RetrievalService(PdfService pdfService,
                            ChunkService chunkService,
                            KeywordSearchService keywordSearchService,
                            RagProperties ragProperties,
                            VectorSearchService vectorSearchService,
                            IndexStorageService indexStorageService) {
        this.pdfService = pdfService;
        this.chunkService = chunkService;
        this.keywordSearchService = keywordSearchService;
        this.vectorSearchService = vectorSearchService;
        this.ragProperties = ragProperties;
        this.indexStorageService = indexStorageService;
    }

    /**
     * 混合检索主方法
     */
    public List<SearchHit> retrieve(String question) {
        ensureIndexReady();

        String originalQuestion = question == null ? "" : question.trim();
        String expandedQuestion = expandQuery(originalQuestion);

        List<TextChunk> candidateChunks = selectCandidateChunks(originalQuestion);

        log.info("原始问题: {}", originalQuestion);
        log.info("扩展问题: {}", expandedQuestion);
        log.info("候选 chunk 数量: {}", candidateChunks.size());

        // 关键词检索：用原始问题
        List<SearchHit> keywordHits = keywordSearchService.search(
                originalQuestion,
                candidateChunks,
                ragProperties.getKeywordTopK()
        );

        // 向量检索：用扩展问题（Lucene KNN）
        List<SearchHit> vectorHits = vectorSearchService.search(
                expandedQuestion,
                candidateChunks,
                ragProperties.getVectorTopK()
        );

        log.info("keywordHits size={}", keywordHits.size());
        for (SearchHit hit : keywordHits) {
            log.info("KW raw: id={}, title={}, topic={}, score={}",
                    hit.getChunkId(), hit.getTitle(), hit.getTopic(), hit.getKeywordScore());
        }

        log.info("vectorHits size={}", vectorHits.size());
        for (SearchHit hit : vectorHits) {
            log.info("VEC raw: id={}, title={}, topic={}, score={}",
                    hit.getChunkId(), hit.getTitle(), hit.getTopic(), hit.getVectorScore());
        }

        return fuseResults(
                keywordHits,
                vectorHits,
                ragProperties.getKeywordWeight(),
                ragProperties.getVectorWeight(),
                ragProperties.getFinalTopK()
        );
    }

    /**
     * 查看当前缓存中的全部 chunk
     */
    public List<TextChunk> getCachedChunks() {
        ensureIndexReady();
        return cachedChunks;
    }

    /**
     * 核心：快照 + Lucene KNN + sidecar cache 的增量同步
     *
     * 流程：
     * 1. 加载旧快照
     * 2. 加载 raw vector sidecar cache
     * 3. 扫描当前 PDF 文件状态
     * 4. 找出 unchanged / changedOrNew / removed
     * 5. 删除 removed/changed 对应旧 chunk 与旧向量文档
     * 6. 只对 changed/new 文件重读、切块、upsert 向量
     * 7. 修补旧 chunk 中丢失的向量
     * 8. 保存新快照 + 保存 sidecar cache
     */
    public synchronized void refreshIndex() {
        log.info("开始执行索引同步（快照 + Lucene KNN + sidecar cache 增量更新）...");

        // 1. 读取旧快照
        IndexSnapshot snapshot = indexStorageService.loadSnapshot();
        List<TextChunk> oldChunks = snapshot.getChunks() == null
                ? new ArrayList<>()
                : snapshot.getChunks();

        Map<String, PdfFileState> oldFileStates = snapshot.getFileStates() == null
                ? new LinkedHashMap<>()
                : snapshot.getFileStates();

        // 2. 恢复旧的 raw vector sidecar cache
        Map<String, double[]> persistedVectors = indexStorageService.loadVectors();
        vectorSearchService.loadPersistedVectors(persistedVectors);

        // 3. 当前文件状态
        Map<String, PdfFileState> currentFileStates = pdfService.buildCurrentFileStates();
        List<File> currentFiles = pdfService.listPdfFiles();

        Set<String> removedSources = new LinkedHashSet<>(oldFileStates.keySet());
        removedSources.removeAll(currentFileStates.keySet());

        Set<String> changedOrNewSources = new LinkedHashSet<>();
        Set<String> unchangedSources = new LinkedHashSet<>();

        for (Map.Entry<String, PdfFileState> entry : currentFileStates.entrySet()) {
            String fileName = entry.getKey();
            PdfFileState currentState = entry.getValue();
            PdfFileState oldState = oldFileStates.get(fileName);

            if (oldState == null || !currentState.sameFingerprint(oldState)) {
                changedOrNewSources.add(fileName);
            } else {
                unchangedSources.add(fileName);
            }
        }

        log.info("未变化文件数: {}", unchangedSources.size());
        log.info("新增/变化文件数: {}", changedOrNewSources.size());
        log.info("删除文件数: {}", removedSources.size());

        // 4. 保留未变化文件对应的 chunk；其余 old chunk 需要删掉对应向量
        List<TextChunk> unchangedChunks = new ArrayList<>();
        List<String> chunkIdsToRemove = new ArrayList<>();

        for (TextChunk chunk : oldChunks) {
            if (chunk == null || chunk.getSource() == null) {
                continue;
            }

            if (unchangedSources.contains(chunk.getSource())) {
                unchangedChunks.add(chunk);
            } else {
                if (chunk.getId() != null) {
                    chunkIdsToRemove.add(chunk.getId());
                }
            }
        }

        // 5. 删除 changed/removed 对应旧向量（Lucene 文档 + sidecar cache）
        vectorSearchService.removeByChunkIds(chunkIdsToRemove);

        // 6. 只处理新增/变化文件
        List<File> filesToProcess = currentFiles.stream()
                .filter(file -> changedOrNewSources.contains(file.getName()))
                .collect(Collectors.toList());

        List<PdfPageDocument> changedDocs = pdfService.loadPdfDocumentsByFiles(filesToProcess);
        List<TextChunk> deltaChunks = chunkService.buildChunks(changedDocs);

        // 7. Lucene KNN 索引增量 upsert + 更新 sidecar cache
        vectorSearchService.upsertChunkVectors(deltaChunks);

        // 8. 修补未变化 chunk 中“缺失向量”的情况
        List<TextChunk> missingVectorChunks = new ArrayList<>();
        for (TextChunk chunk : unchangedChunks) {
            if (chunk.getId() != null && !vectorSearchService.hasVector(chunk.getId())) {
                missingVectorChunks.add(chunk);
            }
        }

        if (!missingVectorChunks.isEmpty()) {
            log.info("发现缺失向量的旧 chunk 数量: {}", missingVectorChunks.size());
            vectorSearchService.upsertChunkVectors(missingVectorChunks);
        }

        // 9. 合并 chunks
        List<TextChunk> mergedChunks = new ArrayList<>();
        mergedChunks.addAll(unchangedChunks);
        mergedChunks.addAll(deltaChunks);

        mergedChunks.sort(Comparator
                .comparing((TextChunk c) -> c.getSource() == null ? "" : c.getSource())
                .thenComparing(c -> c.getPage() == null ? -1 : c.getPage())
                .thenComparing(c -> c.getChunkIndex() == null ? -1 : c.getChunkIndex()));

        this.cachedChunks = mergedChunks;

        // 10. 持久化保存 chunk 快照
        IndexSnapshot newSnapshot = new IndexSnapshot();
        newSnapshot.setChunks(this.cachedChunks);
        newSnapshot.setFileStates(currentFileStates);
        indexStorageService.saveSnapshot(newSnapshot);

        // 11. 持久化保存 raw vector sidecar cache
        indexStorageService.saveVectors(vectorSearchService.exportVectors());

        log.info("索引同步完成，chunk 数量: {}", this.cachedChunks.size());
        log.info("Lucene 向量索引数量: {}", vectorSearchService.getIndexSize());
    }

    public int getVectorIndexSize() {
        return vectorSearchService.getIndexSize();
    }

    private void ensureIndexReady() {
        if (cachedChunks == null || cachedChunks.isEmpty()) {
            refreshIndex();
        }
    }

    /**
     * query 扩展
     *
     * 说明：
     * 目前仍然保留你现在已经调过的规则扩展逻辑，
     * 后续如果你再升级成配置驱动 topic router，这里可以再替换。
     */
    private String expandQuery(String question) {
        if (question == null || question.isBlank()) {
            return "";
        }

        String q = question.trim();
        String lower = q.toLowerCase();

        if (lower.contains("线程池")) {
            q += " Executor ThreadPoolExecutor Executors corePoolSize maximumPoolSize workQueue 拒绝策略 阻塞队列 线程复用";
        }

        if (lower.contains("线程") || lower.contains("并发")) {
            q += " java.util.concurrent JUC Future Callable Runnable AQS 锁";
        }

        if (lower.contains("springboot") || lower.contains("spring")) {
            q += " Spring Boot 自动装配 @EnableAutoConfiguration spring.factories IOC AOP Bean";
        }

        if (lower.contains("注解")) {
            q += " annotation 元注解 @Import @ComponentScan @SpringBootApplication";
        }

        if (lower.contains("mysql") || lower.contains("索引")) {
            q += " B+树 聚簇索引 回表 覆盖索引 最左匹配";
        }

        if (lower.contains("redis") || lower.contains("缓存")) {
            q += " RDB AOF 缓存穿透 缓存击穿 缓存雪崩";
        }

        return q;
    }

    /**
     * 根据问题粗筛 topic，避免全库检索
     */
    private List<TextChunk> selectCandidateChunks(String question) {
        if (question == null || question.isBlank()) {
            return cachedChunks;
        }

        String q = question.toLowerCase();
        Set<String> preferredTopics = new LinkedHashSet<>();

        if (q.contains("线程池") || q.contains("线程") || q.contains("并发") || q.contains("executor")) {
            preferredTopics.add("java-juc");
            preferredTopics.add("java_juc");
        }

        if (q.contains("spring") || q.contains("springboot") || q.contains("ioc") || q.contains("aop") || q.contains("注解")) {
            preferredTopics.add("spring");
        }

        if (q.contains("mysql") || q.contains("索引") || q.contains("事务") || q.contains("mvcc")) {
            preferredTopics.add("mysql");
        }

        if (q.contains("redis") || q.contains("缓存") || q.contains("aof") || q.contains("rdb")) {
            preferredTopics.add("redis");
        }

        if (q.contains("mq") || q.contains("消息队列") || q.contains("kafka") || q.contains("rocketmq") || q.contains("rabbitmq")) {
            preferredTopics.add("mq");
        }

        if (q.contains("jvm") || q.contains("gc") || q.contains("垃圾回收") || q.contains("类加载")) {
            preferredTopics.add("java-jvm");
            preferredTopics.add("java_jvm");
        }

        if (q.contains("hashmap") || q.contains("arraylist") || q.contains("linkedlist") || q.contains("concurrenthashmap") || q.contains("集合")) {
            preferredTopics.add("java-collection");
            preferredTopics.add("java_collection");
        }

        if (preferredTopics.isEmpty()) {
            return cachedChunks;
        }

        List<TextChunk> result = new ArrayList<>();
        for (TextChunk chunk : cachedChunks) {
            if (chunk.getTopic() != null && preferredTopics.contains(chunk.getTopic().toLowerCase())) {
                result.add(chunk);
            }
        }

        return result.isEmpty() ? cachedChunks : result;
    }

    /**
     * 混合检索融合
     */
    private List<SearchHit> fuseResults(List<SearchHit> keywordHits,
                                        List<SearchHit> vectorHits,
                                        double keywordWeight,
                                        double vectorWeight,
                                        int finalTopK) {

        Map<String, SearchHit> merged = new HashMap<>();

        Map<String, Double> normalizedKeywordScores = normalize(keywordHits, true);
        Map<String, Double> normalizedVectorScores = normalize(vectorHits, false);

        if (keywordHits != null) {
            for (SearchHit hit : keywordHits) {
                SearchHit mergedHit = copyHit(hit);
                mergedHit.setKeywordScore(
                        normalizedKeywordScores.getOrDefault(hit.getChunkId(), 0.0)
                );
                mergedHit.setVectorScore(0.0);
                merged.put(hit.getChunkId(), mergedHit);
            }
        }

        if (vectorHits != null) {
            for (SearchHit hit : vectorHits) {
                SearchHit existing = merged.get(hit.getChunkId());

                if (existing == null) {
                    SearchHit mergedHit = copyHit(hit);
                    mergedHit.setKeywordScore(0.0);
                    mergedHit.setVectorScore(
                            normalizedVectorScores.getOrDefault(hit.getChunkId(), 0.0)
                    );
                    merged.put(hit.getChunkId(), mergedHit);
                } else {
                    existing.setVectorScore(
                            normalizedVectorScores.getOrDefault(hit.getChunkId(), 0.0)
                    );
                }
            }
        }

        List<SearchHit> fused = new ArrayList<>();

        for (SearchHit hit : merged.values()) {
            double kw = hit.getKeywordScore() == null ? 0.0 : hit.getKeywordScore();
            double vec = hit.getVectorScore() == null ? 0.0 : hit.getVectorScore();

            double finalScore = kw * keywordWeight + vec * vectorWeight;

            hit.setFinalScore(finalScore);
            hit.setScore(finalScore);

            fused.add(hit);
        }

        fused.sort(Comparator.comparing(SearchHit::getFinalScore).reversed());

        if (fused.size() > finalTopK) {
            return new ArrayList<>(fused.subList(0, finalTopK));
        }

        return fused;
    }

    private Map<String, Double> normalize(List<SearchHit> hits, boolean useKeywordScore) {
        Map<String, Double> result = new HashMap<>();

        if (hits == null || hits.isEmpty()) {
            return result;
        }

        double min = Double.POSITIVE_INFINITY;
        double max = Double.NEGATIVE_INFINITY;

        for (SearchHit hit : hits) {
            double score = useKeywordScore
                    ? (hit.getKeywordScore() == null ? hit.getScore() : hit.getKeywordScore())
                    : (hit.getVectorScore() == null ? hit.getScore() : hit.getVectorScore());

            min = Math.min(min, score);
            max = Math.max(max, score);
        }

        for (SearchHit hit : hits) {
            double raw = useKeywordScore
                    ? (hit.getKeywordScore() == null ? hit.getScore() : hit.getKeywordScore())
                    : (hit.getVectorScore() == null ? hit.getScore() : hit.getVectorScore());

            double normalized;
            if (max - min < 1e-12) {
                normalized = 1.0;
            } else {
                normalized = (raw - min) / (max - min);
            }

            result.put(hit.getChunkId(), normalized);
        }

        return result;
    }

    private SearchHit copyHit(SearchHit hit) {
        SearchHit copy = new SearchHit();

        copy.setChunkId(hit.getChunkId());
        copy.setTitle(hit.getTitle());
        copy.setContent(hit.getContent());
        copy.setSource(hit.getSource());
        copy.setPage(hit.getPage());
        copy.setChunkIndex(hit.getChunkIndex());
        copy.setTopic(hit.getTopic());
        copy.setScore(hit.getScore());
        copy.setKeywordScore(hit.getKeywordScore());
        copy.setVectorScore(hit.getVectorScore());
        copy.setFinalScore(hit.getFinalScore());

        return copy;
    }

    public int getCachedChunkCountWithoutRefresh() {
        return cachedChunks == null ? 0 : cachedChunks.size();
    }

    public int getVectorIndexSizeWithoutRefresh() {
        return vectorSearchService.getIndexSize();
    }
}