package com.tomato.javaragdemo.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tomato.javaragdemo.config.RagProperties;
import com.tomato.javaragdemo.model.index.IndexSnapshot;
import org.springframework.stereotype.Service;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/**
 * 本地索引快照存储服务
 *
 * 说明：
 * 1. 保存 chunk 快照和 fileStates
 * 2. 额外保存 raw vector sidecar cache
 * 3. Lucene 向量索引本身由 Lucene 目录持久化
 */
@Service
public class IndexStorageService {

    /**
     * chunk 快照文件
     */
    private static final String SNAPSHOT_FILE_NAME = "index_snapshot.json";

    /**
     * 原始向量 sidecar 缓存文件
     */
    private static final String VECTOR_SIDE_CAR_FILE_NAME = "vector_sidecar.bin";

    private final RagProperties ragProperties;
    private final ObjectMapper objectMapper;

    public IndexStorageService(RagProperties ragProperties) {
        this.ragProperties = ragProperties;
        this.objectMapper = new ObjectMapper();
    }

    /**
     * 加载 chunk 快照
     */
    public synchronized IndexSnapshot loadSnapshot() {
        try {
            ensureIndexDir();

            File file = getSnapshotFile().toFile();
            if (!file.exists()) {
                return new IndexSnapshot();
            }

            return objectMapper.readValue(file, IndexSnapshot.class);
        } catch (Exception e) {
            throw new RuntimeException("加载本地索引快照失败", e);
        }
    }

    /**
     * 保存 chunk 快照
     */
    public synchronized void saveSnapshot(IndexSnapshot snapshot) {
        try {
            ensureIndexDir();

            File file = getSnapshotFile().toFile();
            objectMapper.writerWithDefaultPrettyPrinter().writeValue(file, snapshot);
        } catch (Exception e) {
            throw new RuntimeException("保存本地索引快照失败", e);
        }
    }

    /**
     * 加载 raw vector sidecar cache
     *
     * 这里保存的是：
     * chunkId -> 原始 double[] 向量
     *
     * 作用：
     * 1. 给 TopicProfileService 构建 centroid
     * 2. 给 QueryRouterService 做语义路由
     * 3. 不用于真正的向量检索
     */
    @SuppressWarnings("unchecked")
    public synchronized Map<String, double[]> loadVectors() {
        try {
            ensureIndexDir();

            File file = getVectorSidecarFile().toFile();
            if (!file.exists()) {
                return new HashMap<>();
            }

            try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(file))) {
                Object obj = ois.readObject();
                if (obj instanceof Map) {
                    return (Map<String, double[]>) obj;
                }
                return new HashMap<>();
            }
        } catch (Exception e) {
            throw new RuntimeException("加载 raw vector sidecar cache 失败", e);
        }
    }

    /**
     * 保存 raw vector sidecar cache
     */
    public synchronized void saveVectors(Map<String, double[]> vectors) {
        try {
            ensureIndexDir();

            File file = getVectorSidecarFile().toFile();
            try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(file))) {
                oos.writeObject(vectors);
            }
        } catch (Exception e) {
            throw new RuntimeException("保存 raw vector sidecar cache 失败", e);
        }
    }

    /**
     * 可选：清理所有本地快照文件
     *
     * 一般只在你想强制重建时使用
     */
    public synchronized void clearSnapshotFiles() {
        try {
            ensureIndexDir();

            Files.deleteIfExists(getSnapshotFile());
            Files.deleteIfExists(getVectorSidecarFile());
        } catch (Exception e) {
            throw new RuntimeException("清理本地索引快照文件失败", e);
        }
    }

    private void ensureIndexDir() throws IOException {
        Files.createDirectories(getIndexDir());
    }

    private Path getIndexDir() {
        String dir = ragProperties.getIndexDir();
        if (dir == null || dir.isBlank()) {
            dir = "rag_index";
        }
        return Path.of(dir);
    }

    private Path getSnapshotFile() {
        return getIndexDir().resolve(SNAPSHOT_FILE_NAME);
    }

    private Path getVectorSidecarFile() {
        return getIndexDir().resolve(VECTOR_SIDE_CAR_FILE_NAME);
    }
}