package com.tomato.javaragdemo.service;

import com.tomato.javaragdemo.config.RagProperties;
import com.tomato.javaragdemo.model.document.TextChunk;
import com.tomato.javaragdemo.model.response.SearchHit;
import org.apache.lucene.analysis.standard.StandardAnalyzer;
import org.apache.lucene.document.*;
import org.apache.lucene.index.*;
import org.apache.lucene.search.*;
import org.apache.lucene.store.Directory;
import org.apache.lucene.store.FSDirectory;
import org.apache.lucene.util.VectorUtil;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 真正的向量索引服务（Lucene KNN + 原始向量 sidecar cache）
 *
 * 设计目标：
 * 1. 查询时走 Lucene KNN，替换线性扫描
 * 2. 仍然保留 chunkId -> 原始向量 的 sidecar cache
 *    用于 TopicProfileService 构建 centroid / 自动路由
 * 3. 支持增量 upsert / delete
 * 4. 支持磁盘持久化 Lucene 索引
 */
@Service
public class VectorSearchService {

    private static final String LUCENE_VECTOR_DIR = "lucene_vector_index";

    private static final String FIELD_CHUNK_ID = "chunkId";
    private static final String FIELD_TOPIC = "topic";
    private static final String FIELD_SOURCE = "source";
    private static final String FIELD_TITLE = "title";
    private static final String FIELD_CONTENT = "content";
    private static final String FIELD_PAGE = "page";
    private static final String FIELD_CHUNK_INDEX = "chunkIndex";
    private static final String FIELD_VECTOR = "vector";

    private final EmbeddingService embeddingService;
    private final RagProperties ragProperties;

    /**
     * Lucene 向量索引
     */
    private Directory directory;
    private IndexWriter indexWriter;
    private SearcherManager searcherManager;

    /**
     * sidecar 原始向量缓存
     *
     * 说明：
     * 1. 不是用来做线性检索
     * 2. 只是为了 TopicProfileService 取原始向量构建 centroid
     * 3. 以及支持调试和补索引
     */
    private final Map<String, double[]> vectorCache = new ConcurrentHashMap<>();

    public VectorSearchService(EmbeddingService embeddingService,
                               RagProperties ragProperties) {
        this.embeddingService = embeddingService;
        this.ragProperties = ragProperties;
        initLucene();
    }

    /**
     * 初始化 Lucene 向量索引
     */
    private void initLucene() {
        try {
            Path indexPath = getLuceneIndexPath();
            Files.createDirectories(indexPath);

            this.directory = FSDirectory.open(indexPath);

            IndexWriterConfig config = new IndexWriterConfig(new StandardAnalyzer());
            config.setOpenMode(IndexWriterConfig.OpenMode.CREATE_OR_APPEND);

            this.indexWriter = new IndexWriter(directory, config);
            this.searcherManager = new SearcherManager(indexWriter, new SearcherFactory());

        } catch (Exception e) {
            throw new RuntimeException("初始化 Lucene 向量索引失败", e);
        }
    }

    /**
     * 全量重建索引
     *
     * 说明：
     * 1. 清空 Lucene 索引
     * 2. 清空 sidecar cache
     * 3. 再把所有 chunk 全量 upsert 进去
     */
    public synchronized void buildIndex(List<TextChunk> chunks) {
        try {
            indexWriter.deleteAll();
            indexWriter.commit();
            maybeRefresh();

            vectorCache.clear();
            upsertChunkVectors(chunks);

        } catch (Exception e) {
            throw new RuntimeException("全量重建 Lucene 向量索引失败", e);
        }
    }

    /**
     * 增量新增 / 更新一批 chunk 的向量
     */
    public synchronized void upsertChunkVectors(List<TextChunk> chunks) {
        if (chunks == null || chunks.isEmpty()) {
            return;
        }

        int success = 0;
        int skipped = 0;
        int failed = 0;

        for (TextChunk chunk : chunks) {
            try {
                if (chunk == null
                        || chunk.getId() == null
                        || chunk.getContent() == null
                        || chunk.getContent().isBlank()) {
                    skipped++;
                    continue;
                }

                String embeddingText = buildEmbeddingText(chunk);
                double[] vector = embeddingService.embed(embeddingText);

                if (vector == null || vector.length == 0) {
                    failed++;
                    continue;
                }

                // 1. 写 Lucene 向量索引
                Document doc = buildDocument(chunk, toFloatArray(vector));
                indexWriter.updateDocument(new Term(FIELD_CHUNK_ID, chunk.getId()), doc);

                // 2. 写 sidecar 原始向量缓存
                vectorCache.put(chunk.getId(), vector);

                success++;

            } catch (Exception e) {
                failed++;
                System.out.println("Lucene 向量 upsert 失败，chunkId="
                        + (chunk == null ? "null" : chunk.getId())
                        + "，原因：" + e.getMessage());
            }
        }

        try {
            indexWriter.commit();
            maybeRefresh();
        } catch (Exception e) {
            throw new RuntimeException("Lucene 提交索引失败", e);
        }

        System.out.println("Lucene 向量增量更新完成：success=" + success
                + ", skipped=" + skipped
                + ", failed=" + failed);
    }

    /**
     * 删除一批 chunk 对应的向量
     */
    public synchronized void removeByChunkIds(Collection<String> chunkIds) {
        if (chunkIds == null || chunkIds.isEmpty()) {
            return;
        }

        try {
            for (String chunkId : chunkIds) {
                if (chunkId != null && !chunkId.isBlank()) {
                    // 删除 Lucene 文档
                    indexWriter.deleteDocuments(new Term(FIELD_CHUNK_ID, chunkId));
                    // 删除 sidecar cache
                    vectorCache.remove(chunkId);
                }
            }

            indexWriter.commit();
            maybeRefresh();
        } catch (Exception e) {
            throw new RuntimeException("删除 Lucene 向量文档失败", e);
        }
    }

    /**
     * 从本地恢复 sidecar 原始向量缓存
     *
     * 注意：
     * 1. 这里只恢复 raw vectors 到内存
     * 2. Lucene 索引本身会从磁盘目录自动恢复
     */
    public synchronized void loadPersistedVectors(Map<String, double[]> persistedVectors) {
        vectorCache.clear();
        if (persistedVectors != null && !persistedVectors.isEmpty()) {
            vectorCache.putAll(persistedVectors);
        }
    }

    /**
     * 导出当前原始向量缓存
     *
     * 供 IndexStorageService 持久化保存
     */
    public synchronized Map<String, double[]> exportVectors() {
        return new HashMap<>(vectorCache);
    }

    /**
     * 关键修复：给 TopicProfileService 使用
     *
     * 作用：
     * 1. 返回某个 chunk 的原始向量
     * 2. 用于构建 topic centroid
     */
    public double[] getVector(String chunkId) {
        return vectorCache.get(chunkId);
    }

    /**
     * 判断某个 chunk 是否已存在向量索引中
     */
    public boolean hasVector(String chunkId) {
        if (chunkId == null || chunkId.isBlank()) {
            return false;
        }

        // 先看 sidecar cache
        if (vectorCache.containsKey(chunkId)) {
            return true;
        }

        IndexSearcher searcher = null;
        try {
            maybeRefresh();
            searcher = searcherManager.acquire();

            Query query = new TermQuery(new Term(FIELD_CHUNK_ID, chunkId));
            TopDocs docs = searcher.search(query, 1);

            return docs.totalHits != null && docs.totalHits.value() > 0;

        } catch (Exception e) {
            throw new RuntimeException("检查 Lucene 向量是否存在失败", e);
        } finally {
            releaseSearcher(searcher);
        }
    }

    /**
     * 真正的 KNN 向量检索
     *
     * 说明：
     * 1. 已经不是线性扫描
     * 2. 先从 Lucene KNN 索引取近邻
     * 3. 再按 candidateChunks 做过滤
     */
    public List<SearchHit> search(String question, List<TextChunk> candidateChunks, int topN) {
        List<SearchHit> hits = new ArrayList<>();

        if (question == null || question.isBlank() || candidateChunks == null || candidateChunks.isEmpty()) {
            return hits;
        }

        IndexSearcher searcher = null;
        try {
            maybeRefresh();

            double[] queryVector = embeddingService.embed(question);
            float[] queryFloatVector = toFloatArray(queryVector);

            Set<String> allowedChunkIds = new HashSet<>();
            for (TextChunk chunk : candidateChunks) {
                if (chunk != null && chunk.getId() != null) {
                    allowedChunkIds.add(chunk.getId());
                }
            }

            int indexSize = getIndexSize();
            int internalK = Math.min(Math.max(topN * 50, 300), Math.max(indexSize, topN));

            searcher = searcherManager.acquire();

            Query knnQuery = new KnnFloatVectorQuery(FIELD_VECTOR, queryFloatVector, internalK);
            TopDocs topDocs = searcher.search(knnQuery, internalK);

            for (ScoreDoc scoreDoc : topDocs.scoreDocs) {
                Document doc = searcher.storedFields().document(scoreDoc.doc);

                String chunkId = doc.get(FIELD_CHUNK_ID);
                if (!allowedChunkIds.contains(chunkId)) {
                    continue;
                }

                SearchHit hit = convertToSearchHit(doc, scoreDoc.score);
                hits.add(hit);

                if (hits.size() >= topN) {
                    break;
                }
            }

            return hits;

        } catch (Exception e) {
            throw new RuntimeException("Lucene KNN 向量检索失败", e);
        } finally {
            releaseSearcher(searcher);
        }
    }

    /**
     * 当前 Lucene 索引文档数
     */
    public int getIndexSize() {
        IndexSearcher searcher = null;
        try {
            maybeRefresh();
            searcher = searcherManager.acquire();
            return searcher.getIndexReader().numDocs();
        } catch (Exception e) {
            throw new RuntimeException("获取 Lucene 索引大小失败", e);
        } finally {
            releaseSearcher(searcher);
        }
    }

    private Document buildDocument(TextChunk chunk, float[] vector) {
        Document doc = new Document();

        doc.add(new StringField(FIELD_CHUNK_ID, safe(chunk.getId()), Field.Store.YES));
        doc.add(new StringField(FIELD_TOPIC, safe(chunk.getTopic()), Field.Store.YES));
        doc.add(new StringField(FIELD_SOURCE, safe(chunk.getSource()), Field.Store.YES));

        doc.add(new StoredField(FIELD_TITLE, safe(chunk.getTitle())));
        doc.add(new StoredField(FIELD_CONTENT, safe(chunk.getContent())));
        doc.add(new StoredField(FIELD_PAGE, chunk.getPage() == null ? -1 : chunk.getPage()));
        doc.add(new StoredField(FIELD_CHUNK_INDEX, chunk.getChunkIndex() == null ? -1 : chunk.getChunkIndex()));

        doc.add(new KnnFloatVectorField(FIELD_VECTOR, vector, VectorSimilarityFunction.COSINE));

        return doc;
    }

    private SearchHit convertToSearchHit(Document doc, float score) {
        SearchHit hit = new SearchHit();

        hit.setChunkId(doc.get(FIELD_CHUNK_ID));
        hit.setTopic(doc.get(FIELD_TOPIC));
        hit.setSource(doc.get(FIELD_SOURCE));
        hit.setTitle(doc.get(FIELD_TITLE));
        hit.setContent(doc.get(FIELD_CONTENT));

        IndexableField pageField = doc.getField(FIELD_PAGE);
        if (pageField != null && pageField.numericValue() != null) {
            hit.setPage(pageField.numericValue().intValue());
        }

        IndexableField chunkIndexField = doc.getField(FIELD_CHUNK_INDEX);
        if (chunkIndexField != null && chunkIndexField.numericValue() != null) {
            hit.setChunkIndex(chunkIndexField.numericValue().intValue());
        }

        hit.setVectorScore((double) score);
        hit.setScore((double) score);

        return hit;
    }

    private String buildEmbeddingText(TextChunk chunk) {
        String title = chunk.getTitle() == null ? "" : chunk.getTitle().trim();
        String content = chunk.getContent() == null ? "" : chunk.getContent().trim();

        if (!title.isBlank()) {
            return title + "\n" + content;
        }
        return content;
    }

    private float[] toFloatArray(double[] vector) {
        float[] result = new float[vector.length];
        for (int i = 0; i < vector.length; i++) {
            result[i] = (float) vector[i];
        }

        // Lucene 推荐：归一化后配合 COSINE
        VectorUtil.l2normalize(result);
        return result;
    }

    private void maybeRefresh() throws IOException {
        searcherManager.maybeRefreshBlocking();
    }

    private void releaseSearcher(IndexSearcher searcher) {
        if (searcher != null) {
            try {
                searcherManager.release(searcher);
            } catch (IOException e) {
                throw new RuntimeException("释放 Lucene searcher 失败", e);
            }
        }
    }

    private Path getLuceneIndexPath() {
        String indexDir = ragProperties.getIndexDir();
        if (indexDir == null || indexDir.isBlank()) {
            indexDir = "rag_index";
        }
        return Path.of(indexDir).resolve(LUCENE_VECTOR_DIR);
    }

    private String safe(String text) {
        return text == null ? "" : text;
    }
}