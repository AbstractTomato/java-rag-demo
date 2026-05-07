package com.tomato.javaragdemo.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;

/**
 * HTTP 客户端配置类
 *
 * @Configuration
 *   表示这是一个配置类
 *
 * @Bean
 *   表示把方法返回值交给 Spring 容器管理
 */
@Configuration
public class RestTemplateConfig {

    @Bean
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }
}
