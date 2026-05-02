package com.tomato.javaragdemo.service;


import com.tomato.javaragdemo.config.RagProperties;
import com.tomato.javaragdemo.model.document.PdfPageDocument;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * PDF读取服务
 * 作用：
 *  1. 扫描 data 目录下所有 PDF 文件
 *  2. 逐页提取文本
 *  3. 对每页文本做清洗
 *  4. 过滤坏页
 *  5. 返回可用的 PdfPageDocument 列表
 *
 *  @Service
 *    表示这是业务层组件，交给 Spring 容器管理
 */
@Service
public class PdfService {

    /*
     * 注入配置类
     * 用于读取 application.yml 中的 rag.data-dir 配置
     */
    private final RagProperties ragProperties;

    /*
     * 注入文本清洗服务
     * 用于对每一页文本做去噪和坏页判断
     */
    private final TextCleanService textCleanService;

    public PdfService(RagProperties ragProperties, TextCleanService textCleanService) {
        this.ragProperties = ragProperties;
        this.textCleanService = textCleanService;
    }

    /*
    读取data目录下的所有pdf
     */
    public List<PdfPageDocument> loadPdfDocuments() {
        List<PdfPageDocument> documents = new ArrayList<>();

        //读取配置中的目录数据
        File dataDir = new File(ragProperties.getDataDir());

        //如果目录不存在,直接返回空列表
        if (!dataDir.exists() || !dataDir.isDirectory()) {
            return documents;
        }

        //只筛选.pdf文件
        File[] pdfFiles = dataDir.listFiles(((dir, name) ->
                name != null && name.toLowerCase().endsWith(".pdf")));

        if (pdfFiles == null || pdfFiles.length == 0){
            return documents;
        }

        //逐个pdf处理
        for (File pdfFile : pdfFiles) {
            List<PdfPageDocument> filePages = extractPagesFromPdf(pdfFile);
            documents.addAll(filePages);
        }
        
        return documents;

    }

    private List<PdfPageDocument> extractPagesFromPdf(File pdfFile) {
        List<PdfPageDocument> pages = new ArrayList<>();

        //pdfbox 3. x 推荐使用loader.loadPDF(File)
        try (PDDocument document = Loader.loadPDF(pdfFile)){
            PDFTextStripper stripper = new PDFTextStripper();

            //尽量按页面上的位置顺序提取
            stripper.setSortByPosition(true);

            int totalPages = document.getNumberOfPages();

            for (int pageNo = 1; pageNo <= totalPages; pageNo++){
                //每次只提取一页
                stripper.setStartPage(pageNo);
                stripper.setEndPage(pageNo);

                String rawText = stripper.getText(document);

                if (rawText == null || rawText.isBlank()){
                    continue;
                }

                //先去噪
                String cleanedText =  textCleanService.removeNoiseText(rawText);

                if (cleanedText.isBlank()){
                    continue;
                }

                //再过滤坏页
                if (textCleanService.isBadPage(cleanedText)){
                    continue;
                }

                PdfPageDocument pdfPageDocument = new PdfPageDocument();
                pdfPageDocument.setSource(pdfFile.getName());
                pdfPageDocument.setPage(pageNo);
                pdfPageDocument.setText(cleanedText);

                pages.add(pdfPageDocument);
            }
        }catch (IOException e){
            throw new RuntimeException("读取pdf文件失败:" + pdfFile.getName(), e);
        }
        return pages;
    }
}
