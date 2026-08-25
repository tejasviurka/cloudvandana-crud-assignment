package com.cloudvandana.crud.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;

@Configuration
public class RestTemplateConfig {

    @Bean
    public RestTemplate restTemplate() {
        // HttpComponentsClientHttpRequestFactory (Apache HttpClient 5) is used instead of
        // the JDK default because Salesforce's sobject update endpoint requires HTTP PATCH,
        // which java.net.HttpURLConnection does not support.
        return new RestTemplate(new HttpComponentsClientHttpRequestFactory());
    }
}
