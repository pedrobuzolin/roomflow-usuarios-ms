package br.com.roomflow.usuarios_ms.controller;

import br.com.roomflow.usuarios_ms.config.SecurityConfig;
import br.com.roomflow.usuarios_ms.dto.AtualizacaoUsuarioDto;
import br.com.roomflow.usuarios_ms.dto.CadastroUsuarioDto;
import br.com.roomflow.usuarios_ms.dto.UsuarioDto;
import br.com.roomflow.usuarios_ms.exception.ConflitoException;
import br.com.roomflow.usuarios_ms.exception.RecursoNaoEncontradoException;
import br.com.roomflow.usuarios_ms.security.RestAccessDeniedHandler;
import br.com.roomflow.usuarios_ms.security.RestAuthenticationEntryPoint;
import br.com.roomflow.usuarios_ms.service.UsuarioService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

@WebMvcTest(UsuarioController.class)
@Import({SecurityConfig.class, RestAuthenticationEntryPoint.class, RestAccessDeniedHandler.class})
class UsuarioControllerTest {
    @MockitoBean
    private UsuarioService usuarioService;
    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @MockitoBean
    private JwtDecoder jwtDecoder;

    private static final SimpleGrantedAuthority ROLE_USER = new SimpleGrantedAuthority("ROLE_USER");
    private static final SimpleGrantedAuthority ROLE_ADMIN = new SimpleGrantedAuthority("ROLE_ADMIN");

    @DisplayName("Quando listar os usuarios")
    @Nested
    class ListarUsuarios {

        @DisplayName("Então deve executar com sucesso")
        @Nested
        class Sucesso {

            @DisplayName("ADMIN listando todos os usuários deve retornar 200")
            @Test
            void adminListaTodos() throws Exception {
                when(usuarioService.buscarTodosUsuarios()).thenReturn(List.of());

                MockHttpServletResponse response = mockMvc.perform(
                        get("/api/v1/usuarios").with(jwt().jwt(j -> j.subject("99")).authorities(ROLE_ADMIN))
                ).andReturn().getResponse();

                assertEquals(200, response.getStatus());
            }

            @DisplayName("ADMIN buscando qualquer usuário deve retornar 200")
            @Test
            void adminBuscaQualquer() throws Exception {
                when(usuarioService.buscarUsuarioPorId(1L)).thenReturn(new UsuarioDto(1L, "Teste", "teste@email.com"));

                MockHttpServletResponse response = mockMvc.perform(
                        get("/api/v1/usuarios/1").with(jwt().jwt(j -> j.subject("99")).authorities(ROLE_ADMIN))
                ).andReturn().getResponse();

                assertEquals(200, response.getStatus());
            }

            @DisplayName("USER buscando o próprio usuário deve retornar 200")
            @Test
            void userBuscaOProprio() throws Exception {
                when(usuarioService.buscarUsuarioPorId(1L)).thenReturn(new UsuarioDto(1L, "Teste", "teste@email.com"));

                MockHttpServletResponse response = mockMvc.perform(
                        get("/api/v1/usuarios/1").with(jwt().jwt(j -> j.subject("1")).authorities(ROLE_USER))
                ).andReturn().getResponse();

                assertEquals(200, response.getStatus());
            }
        }

        @DisplayName("Então deve retornar erro")
        @Nested
        class Falha {

            @DisplayName("ADMIN ao buscar usuario com ID inexistente")
            @Test
            void adminBuscaIDinexistente() throws Exception {
                Long id = 1L;
                when(usuarioService.buscarUsuarioPorId(id)).thenThrow(new RecursoNaoEncontradoException("Usuario não encontrado!"));

                MockHttpServletResponse response = mockMvc.perform(
                        get("/api/v1/usuarios/{id}", id).with(jwt().jwt(j -> j.subject("99")).authorities(ROLE_ADMIN))
                ).andReturn().getResponse();

                assertEquals(404, response.getStatus());
            }

            @DisplayName("Sem token deve retornar 401")
            @Test
            void semToken() throws Exception {
                MockHttpServletResponse response = mockMvc.perform(get("/api/v1/usuarios/1")).andReturn().getResponse();

                assertEquals(401, response.getStatus());
            }

            @DisplayName("USER buscando OUTRO usuário deve retornar 403")
            @Test
            void userBuscaOutro() throws Exception {
                MockHttpServletResponse response = mockMvc.perform(
                        get("/api/v1/usuarios/1").with(jwt().jwt(j -> j.subject("2")).authorities(ROLE_USER))
                ).andReturn().getResponse();

                assertEquals(403, response.getStatus());
            }

            @DisplayName("USER listando todos os usuários deve retornar 403")
            @Test
            void userListaTodos() throws Exception {
                MockHttpServletResponse response = mockMvc.perform(
                        get("/api/v1/usuarios").with(jwt().jwt(j -> j.subject("1")).authorities(ROLE_USER))
                ).andReturn().getResponse();

                assertEquals(403, response.getStatus());
            }
        }
    }

    @DisplayName("Quando cadastrar usuarios")
    @Nested
    class CadastrarUsuario {

        @DisplayName("Então deve executar com sucesso")
        @Nested
        class Sucesso {

            @DisplayName("Dado um usuario com todos os campos")
            @Test
            void dadosValidos() throws Exception {
                CadastroUsuarioDto dto = new CadastroUsuarioDto("Teste", "teste@email.com", "12345678");
                when(usuarioService.cadastrar(dto)).thenReturn(1L);

                MockHttpServletResponse response = mockMvc.perform(
                        post("/api/v1/usuarios")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(dto))
                ).andReturn().getResponse();

                assertEquals(201, response.getStatus());
            }
        }

        @DisplayName("Então deve retornar erro")
        @Nested
        class Falha {

            @DisplayName("Dado um usuario com dados invalidos")
            @Test
            void dadosInvalidos() throws Exception {
                CadastroUsuarioDto dtoInvalido = new CadastroUsuarioDto("", "teste-email", "12345678");

                MockHttpServletResponse response = mockMvc.perform(
                        post("/api/v1/usuarios")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(dtoInvalido))
                ).andReturn().getResponse();

                assertEquals(400, response.getStatus());
            }

            @DisplayName("Dado um usuario com email já cadastrado")
            @Test
            void emailJaCadastrado() throws Exception {
                CadastroUsuarioDto dto = new CadastroUsuarioDto("Teste", "teste@email.com", "12345678");
                when(usuarioService.cadastrar(dto)).thenThrow(new ConflitoException("E-mail já cadastrado!"));

                MockHttpServletResponse response = mockMvc.perform(
                        post("/api/v1/usuarios")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(dto))
                ).andReturn().getResponse();

                assertEquals(409, response.getStatus());
            }

            @DisplayName("Dado um usuario com senha invalida")
            @Test
            void senhaInvalida() throws Exception {
                CadastroUsuarioDto dto = new CadastroUsuarioDto("Teste", "teste@email.com", "1234567");
                when(usuarioService.cadastrar(dto)).thenThrow(new ConflitoException("Senha deve ter entre 8 e 72 caracteres"));

                MockHttpServletResponse response = mockMvc.perform(
                        post("/api/v1/usuarios")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(dto))
                ).andReturn().getResponse();

                assertEquals(400, response.getStatus());
            }
        }
    }

    @DisplayName("Quando atualizar um usuario")
    @Nested
    class AtualizarUsuario {

        @DisplayName("Então deve executar com sucesso")
        @Nested
        class Sucesso {

            @DisplayName("Ao atualizar um usuario com todos os campos")
            @Test
            void dadosValidos() throws Exception {
                Long id = 1L;
                AtualizacaoUsuarioDto dto = new AtualizacaoUsuarioDto("Teste", "teste@email.com");

                MockHttpServletResponse response = mockMvc.perform(
                        put("/api/v1/usuarios/{id}", id).with(jwt().jwt(j -> j.subject("1")).authorities(ROLE_USER))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(dto))
                ).andReturn().getResponse();

                assertEquals(200, response.getStatus());
            }
        }

        @DisplayName("Então deve retornar erro")
        @Nested
        class Falha {

            @DisplayName("Ao atualizar um usuario com dados invalidos")
            @Test
            void dadosInvalidos() throws Exception {
                Long id = 1L;
                AtualizacaoUsuarioDto dto = new AtualizacaoUsuarioDto("", "teste-email");

                MockHttpServletResponse response = mockMvc.perform(
                        put("/api/v1/usuarios/{id}", id).with(jwt().jwt(j -> j.subject("1")).authorities(ROLE_USER))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(dto))
                ).andReturn().getResponse();

                assertEquals(400, response.getStatus());
            }

            @DisplayName("Ao tentar atualizar um usuario inexistente")
            @Test
            void usuarioInexistente() throws Exception {
                Long id = 1L;
                AtualizacaoUsuarioDto dto = new AtualizacaoUsuarioDto("Teste", "teste@email.com");
                doThrow(new RecursoNaoEncontradoException("Usuário não encontrado!"))
                        .when(usuarioService).atualizar(id, dto);

                MockHttpServletResponse response = mockMvc.perform(
                        put("/api/v1/usuarios/{id}", id).with(jwt().jwt(j -> j.subject("1")).authorities(ROLE_USER))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(dto))
                ).andReturn().getResponse();

                assertEquals(404, response.getStatus());
            }
        }
    }

    @DisplayName("Quando anonimizar um usuario")
    @Nested
    class AnonimizarUsuario {
        @DisplayName("Então deve executar com sucesso")
        @Nested
        class Sucesso {

            @DisplayName("ADMIN ao anonimizar um usuario com ID válido deve retornar 204")
            @Test
            void adminAnonimizarUsuarioValido() throws Exception {
                Long id = 1L;

                MockHttpServletResponse response = mockMvc.perform(
                        delete("/api/v1/usuarios/{id}", id).with(jwt().jwt(j -> j.subject("1")).authorities(ROLE_ADMIN))
                ).andReturn().getResponse();

                assertEquals(204, response.getStatus());
            }

            @DisplayName("USER ao anonimizar o próprio usuário deve retornar 204")
            @Test
            void userAnonimizarUsuarioValido() throws Exception {
                Long id = 1L;

                MockHttpServletResponse response = mockMvc.perform(
                        delete("/api/v1/usuarios/{id}", id).with(jwt().jwt(j -> j.subject("1")).authorities(ROLE_USER))
                ).andReturn().getResponse();

                assertEquals(204, response.getStatus());
            }
        }

        @DisplayName("Então deve retornar erro")
        @Nested
        class Falha {

            @DisplayName("ADMIN ao tentar anonimizar usuario com ID inexistente")
            @Test
            void adminAnonimizarUsuarioInexistente() throws Exception {
                Long id = 1L;
                doThrow(new RecursoNaoEncontradoException("Usuário não encontrado!"))
                        .when(usuarioService).deletar(id);

                MockHttpServletResponse response = mockMvc.perform(
                        delete("/api/v1/usuarios/{id}", id).with(jwt().jwt(j -> j.subject("1")).authorities(ROLE_ADMIN))
                ).andReturn().getResponse();

                assertEquals(404, response.getStatus());
            }

            @DisplayName("USER ao tentar anonimizar outro usuario")
            @Test
            void userAnonimizarOutroUsuario() throws Exception {
                Long id = 1L;

                MockHttpServletResponse response = mockMvc.perform(
                        delete("/api/v1/usuarios/{id}", id).with(jwt().jwt(j -> j.subject("2")).authorities(ROLE_USER))
                ).andReturn().getResponse();

                assertEquals(403, response.getStatus());
            }
        }
    }
}