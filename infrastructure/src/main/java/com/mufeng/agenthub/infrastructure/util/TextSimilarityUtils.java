package com.mufeng.agenthub.infrastructure.util;

public class TextSimilarityUtils {
    /**
     * 计算两个文本的相似度（使用Jaro-Winkler距离）
     *
     * @param text1 文本1
     * @param text2 文本2
     * @return 相似度分数 (0.0-1.0)
     */
    public static double calculateTextSimilarity(String text1, String text2) {
        if (text1 == null || text2 == null) {
            return 0.0;
        }

        // 标准化文本（转小写、去空格）
        String t1 = text1.toLowerCase().replaceAll("\\s+", "");
        String t2 = text2.toLowerCase().replaceAll("\\s+", "");

        // 完全匹配
        if (t1.equals(t2)) {
            return 1.0;
        }

        // 包含关系（给予较高分数）
        if (t1.contains(t2) || t2.contains(t1)) {
            int minLen = Math.min(t1.length(), t2.length());
            int maxLen = Math.max(t1.length(), t2.length());
            return 0.8 + 0.2 * ((double) minLen / maxLen);
        }

        // 使用Jaro-Winkler距离
        return jaroWinklerSimilarity(t1, t2);
    }

    /**
     * Jaro-Winkler相似度算法
     */
    public static double jaroWinklerSimilarity(String s1, String s2) {
        if (s1.equals(s2)) {
            return 1.0;
        }

        int len1 = s1.length();
        int len2 = s2.length();

        if (len1 == 0 || len2 == 0) {
            return 0.0;
        }

        int maxDist = Math.max(len1, len2) / 2 - 1;
        boolean[] s1Matches = new boolean[len1];
        boolean[] s2Matches = new boolean[len2];

        int matches = 0;
        int transpositions = 0;

        // 查找匹配
        for (int i = 0; i < len1; i++) {
            int start = Math.max(0, i - maxDist);
            int end = Math.min(i + maxDist + 1, len2);

            for (int j = start; j < end; j++) {
                if (s2Matches[j] || s1.charAt(i) != s2.charAt(j)) {
                    continue;
                }
                s1Matches[i] = true;
                s2Matches[j] = true;
                matches++;
                break;
            }
        }

        if (matches == 0) {
            return 0.0;
        }

        // 计算转置
        int k = 0;
        for (int i = 0; i < len1; i++) {
            if (!s1Matches[i]) {
                continue;
            }
            while (!s2Matches[k]) {
                k++;
            }
            if (s1.charAt(i) != s2.charAt(k)) {
                transpositions++;
            }
            k++;
        }

        double jaro = ((double) matches / len1 + (double) matches / len2
                + (double) (matches - transpositions / 2.0) / matches) / 3.0;

        // Winkler修正
        int prefix = 0;
        for (int i = 0; i < Math.min(4, Math.min(len1, len2)); i++) {
            if (s1.charAt(i) == s2.charAt(i)) {
                prefix++;
            } else {
                break;
            }
        }

        return jaro + prefix * 0.1 * (1.0 - jaro);
    }
}
