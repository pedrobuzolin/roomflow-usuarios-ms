package br.com.roomflow.usuarios_ms.security;

import br.com.roomflow.usuarios_ms.dto.TokenDto;
import br.com.roomflow.usuarios_ms.exception.ApiException;
import br.com.roomflow.usuarios_ms.service.GithubLoginService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerExceptionResolver;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;

@Component
public class GithubLoginHandler implements AuthenticationSuccessHandler, AuthenticationFailureHandler {
    private final GithubLoginService service;
    private final ObjectMapper objectMapper;
    private final HandlerExceptionResolver resolver;

    public GithubLoginHandler(GithubLoginService service,
                              ObjectMapper objectMapper,
                              @Qualifier("handlerExceptionResolver") HandlerExceptionResolver resolver) {
        this.service = service;
        this.objectMapper = objectMapper;
        this.resolver = resolver;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws IOException {
        OAuth2User githubUser = (OAuth2User) authentication.getPrincipal();
        Number id = githubUser.getAttribute("id");
        String login = githubUser.getAttribute("login");
        String nome = githubUser.getAttribute("name");

        TokenDto token;
        try {
            token = service.entrar(id.longValue(), login, nome);
        } catch (ApiException ex) {
            resolver.resolveException(request, response, null, ex);
            return;
        } finally {
            HttpSession session = request.getSession(false);
            if (session != null) {
                session.invalidate();
            }
        }

        response.setStatus(HttpServletResponse.SC_OK);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(objectMapper.writeValueAsString(token));
    }

    @Override
    public void onAuthenticationFailure(HttpServletRequest request, HttpServletResponse response,
                                        AuthenticationException exception) {
        resolver.resolveException(request, response, null, exception);
    }
}
