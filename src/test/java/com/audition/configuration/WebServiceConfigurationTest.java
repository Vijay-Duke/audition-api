package com.audition.configuration;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.web.client.RestTemplate;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.PropertyNamingStrategies;
import tools.jackson.databind.cfg.DateTimeFeature;
import tools.jackson.databind.json.JsonMapper;

@DisplayName("WebServiceConfiguration Tests")
class WebServiceConfigurationTest {

    private WebServiceConfiguration configuration;

    @BeforeEach
    void setUp() {
        final AuditionApiProperties apiProperties = new AuditionApiProperties();
        apiProperties.setBaseUrl("https://api.example.com");
        apiProperties.setPostsPath("/posts");
        apiProperties.setCommentsPath("/comments");
        apiProperties.setConnectTimeoutMs(5000);
        apiProperties.setReadTimeoutMs(10_000);
        configuration = new WebServiceConfiguration(apiProperties);
    }

    @Nested
    @DisplayName("objectMapper() Tests")
    class ObjectMapperTests {

        @Test
        @DisplayName("Should create ObjectMapper bean")
        void shouldCreateObjectMapperBean() {
            // Act
            final JsonMapper objectMapper = configuration.objectMapper();

            // Assert
            assertThat(objectMapper).isNotNull();
        }

        @Test
        @DisplayName("Should configure ObjectMapper to not fail on unknown properties")
        void shouldConfigureNotFailOnUnknownProperties() {
            // Act
            final JsonMapper objectMapper = configuration.objectMapper();

            // Assert
            assertThat(objectMapper.deserializationConfig()
                .isEnabled(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)).isFalse();
        }

        @Test
        @DisplayName("Should configure ObjectMapper with lower camel case naming strategy")
        void shouldConfigureLowerCamelCaseNaming() {
            // Act
            final JsonMapper objectMapper = configuration.objectMapper();

            // Assert
            assertThat(objectMapper.serializationConfig().getPropertyNamingStrategy())
                .isEqualTo(PropertyNamingStrategies.LOWER_CAMEL_CASE);
        }

        @Test
        @DisplayName("Should configure ObjectMapper to exclude null values")
        void shouldExcludeNullValues() {
            // Act
            final JsonMapper objectMapper = configuration.objectMapper();

            // Assert
            assertThat(objectMapper.serializationConfig()
                .getDefaultPropertyInclusion().getValueInclusion())
                .isEqualTo(JsonInclude.Include.NON_EMPTY);
        }

        @Test
        @DisplayName("Should configure ObjectMapper to not write dates as timestamps")
        void shouldNotWriteDatesAsTimestamps() {
            // Act
            final JsonMapper objectMapper = configuration.objectMapper();

            // Assert
            assertThat(objectMapper.serializationConfig()
                .isEnabled(DateTimeFeature.WRITE_DATES_AS_TIMESTAMPS)).isFalse();
        }

        @Test
        @DisplayName("Should round-trip Java time values as ISO dates")
        void shouldRoundTripJavaTime() {
            // Act
            final JsonMapper objectMapper = configuration.objectMapper();

            // Assert
            final LocalDate date = LocalDate.of(2026, 1, 2);
            final String json = objectMapper.writeValueAsString(date);
            assertThat(json).isEqualTo("\"2026-01-02\"");
            assertThat(objectMapper.readValue(json, LocalDate.class)).isEqualTo(date);
        }
    }

    @Nested
    @DisplayName("restTemplate() Tests")
    class RestTemplateTests {

        @Test
        @DisplayName("Should create RestTemplate bean")
        void shouldCreateRestTemplateBean() {
            // Arrange
            final JsonMapper objectMapper = configuration.objectMapper();

            // Act
            final RestTemplate restTemplate = configuration.restTemplate(objectMapper);

            // Assert
            assertThat(restTemplate).isNotNull();
        }

        @Test
        @DisplayName("Should configure RestTemplate with Jackson message converter")
        void shouldConfigureJacksonMessageConverter() {
            // Arrange
            final JsonMapper objectMapper = configuration.objectMapper();

            // Act
            final RestTemplate restTemplate = configuration.restTemplate(objectMapper);

            // Assert - RestTemplate preserves default converters, just replaces Jackson one
            assertThat(restTemplate.getMessageConverters())
                .isNotEmpty()
                .anyMatch(converter -> converter instanceof JacksonJsonHttpMessageConverter);
        }

        @Test
        @DisplayName("Should configure RestTemplate with request factory")
        void shouldConfigureRequestFactory() {
            // Arrange
            final JsonMapper objectMapper = configuration.objectMapper();

            // Act
            final RestTemplate restTemplate = configuration.restTemplate(objectMapper);

            // Assert - Request factory is configured (BufferingClientHttpRequestFactory wrapped by InterceptingClientHttpRequestFactory)
            assertThat(restTemplate.getRequestFactory()).isNotNull();
        }

        @Test
        @DisplayName("Should configure RestTemplate with logging interceptor")
        void shouldConfigureLoggingInterceptor() {
            // Arrange
            final JsonMapper objectMapper = configuration.objectMapper();

            // Act
            final RestTemplate restTemplate = configuration.restTemplate(objectMapper);

            // Assert
            assertThat(restTemplate.getInterceptors())
                .hasSize(1)
                .hasAtLeastOneElementOfType(RestTemplateLoggingInterceptor.class);
        }

        @Test
        @DisplayName("RestTemplate message converter should use provided ObjectMapper")
        void restTemplateMessageConverterShouldUseProvidedObjectMapper() {
            // Arrange
            final JsonMapper objectMapper = configuration.objectMapper();

            // Act
            final RestTemplate restTemplate = configuration.restTemplate(objectMapper);

            // Assert - find the Jackson converter and verify it uses our ObjectMapper
            final JacksonJsonHttpMessageConverter jacksonConverter = restTemplate.getMessageConverters()
                .stream()
                .filter(JacksonJsonHttpMessageConverter.class::isInstance)
                .map(JacksonJsonHttpMessageConverter.class::cast)
                .findFirst()
                .orElseThrow();
            assertThat(jacksonConverter.getMapper()).isEqualTo(objectMapper);
        }
    }
}
