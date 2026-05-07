package com.tomato.javaragdemo.model.index;


/**
 * PDF 文件状态
 *
 * 作用:
 * 1.记录某个pdf当前文件状态的指纹
 * 2.用于判断该pdf是否发生变化
 *
 * 这里采用:
 * - 文件名
 * - 文件大小
 * - 最后修改时间
 */
public class PdfFileState {

    private String fileName;

    private long fileSize;

    private long lastModified;

    public PdfFileState() {
    }

    public PdfFileState(String fileName, long fileSize, long lastModified) {
        this.fileName = fileName;
        this.fileSize = fileSize;
        this.lastModified = lastModified;
    }

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public long getFileSize() {
        return fileSize;
    }

    public void setFileSize(long fileSize) {
        this.fileSize = fileSize;
    }

    public long getLastModified() {
        return lastModified;
    }

    public void setLastModified(long lastModified) {
        this.lastModified = lastModified;
    }

    //判断两个文件状态是否相同
    public boolean sameFingerprint(PdfFileState other){
        if (other == null){
            return false;
        }

        return this.fileSize == other.fileSize
                && this.lastModified == other.lastModified
                && ((this.fileName == null && other.fileName == null)
                || (this.fileName != null && this.fileName.equalsIgnoreCase(other.fileName)));
    }
}
