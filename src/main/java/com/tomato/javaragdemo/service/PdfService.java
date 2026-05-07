package com.tomato.javaragdemo.service;

import com.tomato.javaragdemo.config.RagProperties;
import com.tomato.javaragdemo.model.document.PdfPageDocument;
import com.tomato.javaragdemo.model.index.PdfFileState;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.util.*;

/**
 * PDF 读取服务
 *
 * 作用：
 * 1. 扫描 data 目录下所有 PDF
 * 2. 逐页提取文本
 * 3. 支持“只读取指定文件集合”
 * 4. 支持构建当前文件状态（用于增量更新）
 */
@Service
public class PdfService {

    private final RagProperties ragProperties;
    private final TextCleanService textCleanService;

    public PdfService(RagProperties ragProperties, TextCleanService textCleanService) {
        this.ragProperties = ragProperties;
        this.textCleanService = textCleanService;
    }

    /**
     * 列出当前 data 目录下的全部 PDF 文件
     */
    public List<File> listPdfFiles() {
        File dataDir = new File(ragProperties.getDataDir());
        if (!dataDir.exists() || !dataDir.isDirectory()) {
            return new ArrayList<>();
        }

        File[] pdfFiles = dataDir.listFiles((dir, name) ->
                name != null && name.toLowerCase().endsWith(".pdf"));

        if (pdfFiles == null || pdfFiles.length == 0) {
            return new ArrayList<>();
        }

        List<File> result = new ArrayList<>(Arrays.asList(pdfFiles));
        result.sort(Comparator.comparing(File::getName));
        return result;
    }

    /**
     * 构建当前 PDF 文件状态
     *
     * 用于和上一次索引快照对比，判断：
     * - 新增文件
     * - 修改文件
     * - 删除文件
     */
    public Map<String, PdfFileState> buildCurrentFileStates() {
        Map<String, PdfFileState> states = new LinkedHashMap<>();

        for (File file : listPdfFiles()) {
            PdfFileState state = new PdfFileState(
                    file.getName(),
                    file.length(),
                    file.lastModified()
            );
            states.put(file.getName(), state);
        }

        return states;
    }

    /**
     * 读取全部 PDF 文档
     */
    public List<PdfPageDocument> loadPdfDocuments() {
        return loadPdfDocumentsByFiles(listPdfFiles());
    }

    /**
     * 只读取指定 PDF 文件
     *
     * 这是实现增量更新的关键入口：
     * 只处理新增或变化的文件，而不是全量重读。
     */
    public List<PdfPageDocument> loadPdfDocumentsByFiles(Collection<File> pdfFiles) {
        List<PdfPageDocument> documents = new ArrayList<>();

        if (pdfFiles == null || pdfFiles.isEmpty()) {
            return documents;
        }

        for (File pdfFile : pdfFiles) {
            documents.addAll(extractPagesFromPdf(pdfFile));
        }

        return documents;
    }

    /**
     * 从单个 PDF 提取页文本
     */
    private List<PdfPageDocument> extractPagesFromPdf(File pdfFile) {
        List<PdfPageDocument> pages = new ArrayList<>();

        try (PDDocument document = Loader.loadPDF(pdfFile)) {
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(true);

            int totalPages = document.getNumberOfPages();

            for (int pageNo = 1; pageNo <= totalPages; pageNo++) {
                stripper.setStartPage(pageNo);
                stripper.setEndPage(pageNo);

                String rawText = stripper.getText(document);

                if (rawText == null || rawText.isBlank()) {
                    continue;
                }

                String cleanedText = textCleanService.removeNoiseText(rawText);
                if (cleanedText.isBlank()) {
                    continue;
                }

                if (textCleanService.isBadPage(cleanedText)) {
                    continue;
                }

                PdfPageDocument doc = new PdfPageDocument();
                doc.setSource(pdfFile.getName());
                doc.setPage(pageNo);
                doc.setText(cleanedText);

                pages.add(doc);
            }

        } catch (IOException e) {
            throw new RuntimeException("读取 PDF 失败: " + pdfFile.getName(), e);
        }

        return pages;
    }
}