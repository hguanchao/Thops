package com.th.devops.biz.insight;

import java.util.ArrayList;
import java.util.List;

/**
 * 知识文档切块：按段落与长度切分，保留段落边界
 */
public final class KbSplitter {

    public static final int DEFAULT_CHUNK_SIZE = 800;

    private KbSplitter() {
    }

    /**
     * 切分文档
     *
     * @param content   原文
     * @param chunkSize 单块最大字符数
     * @return 切块列表
     */
    public static List<String> split(String content, int chunkSize) {
        if (content == null || content.isBlank()) {
            return List.of();
        }
        int size = chunkSize <= 0 ? DEFAULT_CHUNK_SIZE : chunkSize;
        List<String> chunks = new ArrayList<>();
        StringBuilder buffer = new StringBuilder();
        for (String paragraph : content.split("\\n+")) {
            String text = paragraph.trim();
            if (text.isEmpty()) {
                continue;
            }
            while (text.length() > size) {
                if (buffer.length() > 0) {
                    chunks.add(buffer.toString().trim());
                    buffer.setLength(0);
                }
                int cut = lastSpaceBefore(text, size);
                chunks.add(text.substring(0, cut).trim());
                text = text.substring(cut).trim();
            }
            if (buffer.length() + text.length() + 1 > size && buffer.length() > 0) {
                chunks.add(buffer.toString().trim());
                buffer.setLength(0);
            }
            if (buffer.length() > 0) {
                buffer.append('\n');
            }
            buffer.append(text);
        }
        if (buffer.length() > 0) {
            chunks.add(buffer.toString().trim());
        }
        return chunks;
    }

    private static int lastSpaceBefore(String text, int size) {
        int space = text.lastIndexOf(' ', size);
        return space > size / 2 ? space : size;
    }
}
