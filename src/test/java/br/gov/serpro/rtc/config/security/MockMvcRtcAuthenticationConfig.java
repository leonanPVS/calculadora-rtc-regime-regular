package br.gov.serpro.rtc.config.security;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpHeaders;

@Configuration(proxyBeanMethods = false)
@Profile("testes")
class MockMvcRtcAuthenticationConfig {

    @Bean
    MockMvcBuilderCustomizer rtcAuthentication(@Value("${RTC_API_TOKEN}") String apiToken) {
        return builder -> builder.defaultRequest(get("/")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + apiToken));
    }
}
