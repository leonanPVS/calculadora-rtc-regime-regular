/*
 * Versão de Homologação/Testes
 */
package br.gov.serpro.rtc.config.security;

import static org.springframework.security.config.http.SessionCreationPolicy.STATELESS;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.web.configurers.HeadersConfigurer.FrameOptionsConfig;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;

/**
 * Configura a cadeia de segurança HTTP da aplicação com sessão stateless e
 * autenticação por credencial compartilhada com o servidor do RTC em prática.
 */
@Configuration
@EnableWebSecurity
public class WebSecurityConfig {

    @Bean
    SecurityFilterChain localFilterChain(HttpSecurity http,
            @Value("${RTC_API_TOKEN:}") String apiToken,
            @Value("${RTC_API_TOKEN_SHA256:}") String apiTokenDigest) throws Exception {
        return http
            // necessario para colocar o Swagger dentro de um frame no frontend do portal da RTC
            .headers(headers -> headers.frameOptions(FrameOptionsConfig::sameOrigin))
            .formLogin(AbstractHttpConfigurer::disable)
            .logout(AbstractHttpConfigurer::disable)
            .csrf(AbstractHttpConfigurer::disable)
            .httpBasic(AbstractHttpConfigurer::disable)
            .anonymous(AbstractHttpConfigurer::disable)
            .sessionManagement(configurer -> configurer.sessionCreationPolicy(STATELESS))
            .addFilterBefore(new RtcApiTokenFilter(apiToken, apiTokenDigest), AuthorizationFilter.class)
            .authorizeHttpRequests(configurer -> configurer.anyRequest().permitAll())
            .build();
    }

}
