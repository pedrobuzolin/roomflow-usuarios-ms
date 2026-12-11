package br.com.roomflow.usuarios_ms.config;

import br.com.roomflow.usuarios_ms.security.GithubLoginHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class GithubSecurityConfig {
    @Bean
    @Order(1)
    public SecurityFilterChain githubFilterChain(HttpSecurity http, GithubLoginHandler handler) throws Exception {
        http
                .securityMatcher("/oauth2/**", "/login/oauth2/**")
                .authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED))
                .oauth2Login(oauth -> oauth
                        .successHandler(handler)
                        .failureHandler(handler));

        return http.build();
    }
}
