package com.tomato.javaragdemo.service;

import com.tomato.javaragdemo.model.llm.PromptBundle;
import com.tomato.javaragdemo.model.response.SearchHit;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Prompt 组装服务
 *
 * 作用：
 * 1. 把用户问题和检索结果组织成适合大模型输入的 Prompt
 * 2. 明确约束模型“必须基于上下文回答”
 * 3. 在上下文不足时，让模型明确说明“无法完整回答”
 */

@Service
public class PromptService {

    /*
    最多取多少条检索结果进入prompt
    这里先固定为5
     */
    private static final int MAX_HITS = 5;

    /*
    每条检索结果最多截断多少字符
    这样做是为了控制prompt长度
     */
    private static final int MAX_CHARS_PER_HIT = 500;

    /*
    对外主方法:
    根据question + hits 构造PromptBundle
     */
    public PromptBundle buildPromptBundle(String question, List<SearchHit> hits){

        PromptBundle bundle = new PromptBundle();
        bundle.setSystemPrompt(buildSystemPrompt());
        bundle.setUserPrompt(buildUserPrompt(question, hits));

        return bundle;
    }

    /*
     * 构造系统提示词
     * 作用：
     * 1. 约束模型角色
     * 2. 强调必须基于检索上下文回答
     * 3. 上下文不足时不能胡编
     */
    private String buildSystemPrompt() {
        return """
                你是一个知识库问答助手。
                你必须严格基于给定的检索上下文回答问题，不要编造上下文中没有的信息。
                如果上下文不足以完整回答，请明确说明“根据当前检索到的资料，无法完整回答这个问题”。
                回答要求：
                1. 先直接回答问题
                2. 再分点补充说明
                3. 最后列出参考来源（文件名 + 页码）
                4. 使用中文回答
                """;
    }

    /*
     * 构造用户提示词
     * 结构:
     * 1.用户问题
     * 2.检索到的上下文
     */
    private String buildUserPrompt(String question, List<SearchHit> hits){
        StringBuilder builder = new StringBuilder();

        builder.append("用户问题: \n");
        builder.append(question == null ? "" : question.trim());
        builder.append("\n\n");

        builder.append("检索到的上下文: \n");

        if (hits == null || hits.isEmpty()){
            builder.append("(当前没有检索到相关上下文) \n");
        }else {
            int limit = Math.min(MAX_HITS, hits.size());

            for (int i = 0; i < limit; i++) {
                SearchHit hit = hits.get(i);

                builder.append("[上下文 " ).append( i + 1).append("]\n");
                builder.append("来源文件: ").append(nullToEmpty(hit.getSource())).append("\n");
                builder.append("页码: ").append(hit.getPage() == null ? "" : hit.getPage()).append("\n");
                builder.append("标题: ").append(nullToEmpty(hit.getTitle())).append("\n");
                builder.append("内容:\n");
                builder.append(safeCut(hit.getContent(), MAX_CHARS_PER_HIT)).append("\n\n");
            }
        }

        return builder.toString();
    }

    /*
    安全截断文本,防止文本过长
     */
    private String safeCut(String text, int maxLen){
        if (text == null){
            return text;
        }

        String trimmed = text.trim();
        if (trimmed.length() < maxLen){
            return trimmed;
        }

        return trimmed.substring(0, maxLen) + "...";
    }

    private String nullToEmpty(String value){
        return value == null ? "" : value;
    }
}
