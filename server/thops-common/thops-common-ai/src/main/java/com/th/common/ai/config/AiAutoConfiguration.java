package com.th.common.ai.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.model.chat.client.autoconfigure.ChatClientBuilderConfigurer;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.context.annotation.Bean;

/**
 * AI 工具类自动配置。
 */
@AutoConfiguration
@ConditionalOnClass(ChatClient.class)
public class AiAutoConfiguration {

    @Bean("OpenAiChatClient")
    public ChatClient openAiChatClient(OpenAiChatModel chatModel, ChatClientBuilderConfigurer configurer) {
        ChatClient.Builder builder = ChatClient.builder(chatModel);
        // 保留观测、advisor、tool自动能力（2.x重要）
        configurer.configure(builder);
        return builder.build();
    }
}
