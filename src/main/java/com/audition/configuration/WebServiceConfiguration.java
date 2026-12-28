package com.audition.configuration;

import com.fasterxml.jackson.annotation.JsonInclude;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.BufferingClientHttpRequestFactory;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.PropertyNamingStrategies;
import tools.jackson.databind.cfg.DateTimeFeature;
import tools.jackson.databind.json.JsonMapper;

@Configuration
@EnableConfigurationProperties(AuditionApiProperties.class)
public class WebServiceConfiguration implements WebMvcConfigurer {

    private final AuditionApiProperties apiProperties;

    public WebServiceConfiguration(final AuditionApiProperties apiProperties) {
        this.apiProperties = apiProperties;
    }

    @Bean
    public JsonMapper objectMapper() {
        return JsonMapper.builder()
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .disable(DateTimeFeature.WRITE_DATES_AS_TIMESTAMPS)
            .propertyNamingStrategy(PropertyNamingStrategies.LOWER_CAMEL_CASE)
            .changeDefaultPropertyInclusion(inclusion -> inclusion.withValueInclusion(JsonInclude.Include.NON_EMPTY))
            .build();
    }

    @Bean
    public RestTemplate restTemplate(final JsonMapper objectMapper) {
        // Wrap with BufferingClientHttpRequestFactory to allow response body to be read multiple times (for logging)
        final RestTemplate restTemplate = new RestTemplate(
            new BufferingClientHttpRequestFactory(createClientFactory()));
        restTemplate.getMessageConverters().replaceAll(converter ->
            converter instanceof JacksonJsonHttpMessageConverter
                ? new JacksonJsonHttpMessageConverter(objectMapper)
                : converter
        );
        restTemplate.getInterceptors().add(new RestTemplateLoggingInterceptor());
        return restTemplate;
    }

    private SimpleClientHttpRequestFactory createClientFactory() {
        final SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(apiProperties.getConnectTimeoutMs());
        requestFactory.setReadTimeout(apiProperties.getReadTimeoutMs());
        return requestFactory;
    }
}
