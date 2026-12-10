package br.gov.serpro.rtc.config.security;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import jakarta.servlet.Filter;

@SpringJUnitWebConfig(WebSecurityConfigTest.MvcConfig.class)
@ActiveProfiles("rtc-auth-chain-test")
@TestPropertySource(properties = "RTC_API_TOKEN=credencial-ficticia")
class WebSecurityConfigTest {

    private static final String CALCULO = "/api/calculadora/calcular";
    private static final String BEARER = "Bearer credencial-ficticia";

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private Filter springSecurityFilterChain;

    private MockMvc mvc;

    @BeforeEach
    void configurarMvc() {
        mvc = MockMvcBuilders.webAppContextSetup(context)
                .addFilters(springSecurityFilterChain)
                .build();
    }

    @Test
    void permitePostComCredencialValida() throws Exception {
        mvc.perform(post(CALCULO).contextPath("/api").header(HttpHeaders.AUTHORIZATION, BEARER))
                .andExpect(status().isOk())
                .andExpect(content().string("calculado"));
    }

    @Test
    void recusaCredencialAusenteIncorretaOuDuplicada() throws Exception {
        mvc.perform(post(CALCULO).contextPath("/api"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Bearer"));
        mvc.perform(post(CALCULO).contextPath("/api").header(HttpHeaders.AUTHORIZATION, "Bearer incorreta"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post(CALCULO).contextPath("/api").header(HttpHeaders.AUTHORIZATION, BEARER, BEARER))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void protegeOutrasRotasERecusaPreflightSemCredencial() throws Exception {
        mvc.perform(get("/api/api-docs").contextPath("/api"))
                .andExpect(status().isUnauthorized());
        mvc.perform(options(CALCULO).contextPath("/api")
                .header(HttpHeaders.ORIGIN, "https://site.example")
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().doesNotExist(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN));
    }

    @Test
    void recusaAcessoQuandoTokenNaoFoiConfigurado() throws Exception {
        MockMvc mvcSemToken = MockMvcBuilders.standaloneSetup(new CalculoController())
                .addFilters(new RtcApiTokenFilter(""))
                .build();
        mvcSemToken.perform(post(CALCULO).contextPath("/api").header(HttpHeaders.AUTHORIZATION, BEARER))
                .andExpect(status().isUnauthorized());
    }

    @Configuration(proxyBeanMethods = false)
    @Profile("rtc-auth-chain-test")
    @EnableWebMvc
    @Import(WebSecurityConfig.class)
    static class MvcConfig {

        @Bean
        CalculoController calculoController() {
            return new CalculoController();
        }
    }

    @RestController
    @Profile("rtc-auth-chain-test")
    static class CalculoController {

        @PostMapping("/calculadora/calcular")
        String calcular() {
            return "calculado";
        }
    }
}
