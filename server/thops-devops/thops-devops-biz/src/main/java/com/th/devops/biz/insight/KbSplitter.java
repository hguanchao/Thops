package com.th.devops.biz.insight;

import java.util.ArrayList;
import java.util.List;

/**
 * 知识文档切块器。
 *
 * <p>中文文档几乎不含空格，按空格折行会在句中硬切，导致答案跨块时任一块都不完整。
 * 这里先按中文句末标点（。！？；）切成语义完整的句子，再组装成块；
 * 行与行之间保留换行，标题、列表、代码不会被粘成一行。
 *
 * <p>块与块之间按句子重叠，避免答案恰好落在边界上被切断。
 * 重叠只在装得下整句时保留，所以只少不多，也不会从句子中间开始下一块。
 */
public final class KbSplitter {

    /** 默认块长（字符数），约 500~800 汉字是常见取值 */
    public static final int DEFAULT_CHUNK_SIZE = 800;

    /** 默认重叠长度（字符数），约块长的 1/8 */
    public static final int DEFAULT_OVERLAP = 100;

    /** 句末标点：中文句号/叹号/问号/分号 */
    private static final String SENTENCE_ENDINGS = "。！？；";

    /** 行分隔符 token */
    private static final String LINE_BREAK = "\n";

    private KbSplitter() {
    }

    /**
     * 按默认参数切块
     *
     * @param content 原文
     * @return 切块列表
     */
    public static List<String> split(String content) {
        return split(content, DEFAULT_CHUNK_SIZE, DEFAULT_OVERLAP);
    }

    /**
     * 切分文档为带重叠的块（兼容旧的两参数调用，使用默认重叠）
     *
     * @param content   原文
     * @param chunkSize 单块最大字符数
     * @return 切块列表
     */
    public static List<String> split(String content, int chunkSize) {
        return split(content, chunkSize, DEFAULT_OVERLAP);
    }

    /**
     * 切分文档为带重叠的块。
     *
     * <p>算法：
     * <ol>
     *   <li>按行拆分，去掉空行；</li>
     *   <li>每行按句末标点切成句子；单句超过块长时优先在空格处折行（英文不切断单词），没有空格才按字符硬切；</li>
     *   <li>按顺序把句子装进块，单块不超过 chunkSize，行之间保留换行；</li>
     *   <li>下一块回退到本块尾部的整句作为重叠，重叠长度不超过 overlap；</li>
     *   <li>重叠之后装不下新句子时放弃这一块，保证每块都有新内容。</li>
     * </ol>
     *
     * @param content   原文
     * @param chunkSize 单块最大字符数，非正数时取默认值
     * @param overlap   重叠字符数，负数按 0 处理，超过块长一半时按一半处理
     * @return 切块列表
     */
    public static List<String> split(String content, int chunkSize, int overlap) {
        if (content == null || content.isBlank()) {
            return List.of();
        }
        int size = chunkSize <= 0 ? DEFAULT_CHUNK_SIZE : chunkSize;
        // 重叠不超过块长一半，给下一块的新内容留出空间
        int ov = Math.max(0, Math.min(overlap, size / 2));
        List<String> tokens = tokenize(content, size);

        List<String> chunks = new ArrayList<>();
        int start = 0;
        int covered = 0;
        while (start < tokens.size()) {
            int end = start;
            int length = 0;
            while (end < tokens.size() && length + tokens.get(end).length() <= size) {
                length += tokens.get(end).length();
                end++;
            }
            if (end > covered) {
                chunks.add(String.join("", tokens.subList(start, end)).trim());
                if (end == tokens.size()) {
                    break;
                }
                covered = end;
                start = ov > 0 ? overlapStart(tokens, start, end, ov) : end;
            } else {
                // 重叠之后装不下任何新句子：放弃重叠，从未覆盖处继续
                start = end;
            }
        }
        return chunks;
    }

    /**
     * 取下一块的起点：从本块尾部向前收集整句作为重叠，累计长度不超过 overlap。
     *
     * @param start 本块起点（不含）
     * @param end   本块终点（不含）
     * @return 句子下标，落在 (start, end] 内；凑不出重叠句子时返回 end
     */
    private static int overlapStart(List<String> tokens, int start, int end, int overlap) {
        int next = end;
        int length = 0;
        for (int i = end - 1; i > start; i--) {
            String token = tokens.get(i);
            if (length + token.length() > overlap) {
                break;
            }
            length += token.length();
            if (!LINE_BREAK.equals(token)) {
                next = i;
            }
        }
        return next;
    }

    /**
     * 把原文切成 token：句子与行分隔符，非空行之间补一个换行。
     */
    private static List<String> tokenize(String content, int size) {
        List<String> tokens = new ArrayList<>();
        for (String line : content.split("\n")) {
            String text = line.trim();
            if (text.isEmpty()) {
                continue;
            }
            if (!tokens.isEmpty()) {
                tokens.add(LINE_BREAK);
            }
            int begin = 0;
            for (int i = 0; i < text.length(); i++) {
                if (SENTENCE_ENDINGS.indexOf(text.charAt(i)) >= 0) {
                    addPieces(tokens, text.substring(begin, i + 1), size);
                    begin = i + 1;
                }
            }
            addPieces(tokens, text.substring(begin), size);
        }
        return tokens;
    }

    /**
     * 添加一个句子；超过块长时在空格处折行（英文不切断单词），没有空格才按字符硬切。
     * 折行处的空格留在本片末尾，两片落在同一块时单词不会粘在一起。
     */
    private static void addPieces(List<String> tokens, String sentence, int size) {
        String rest = sentence;
        while (rest.length() > size) {
            int space = rest.lastIndexOf(' ', size - 1);
            int cut = space > 0 ? space + 1 : size;
            tokens.add(rest.substring(0, cut));
            rest = rest.substring(cut);
        }
        if (!rest.isBlank()) {
            tokens.add(rest);
        }
    }
}
