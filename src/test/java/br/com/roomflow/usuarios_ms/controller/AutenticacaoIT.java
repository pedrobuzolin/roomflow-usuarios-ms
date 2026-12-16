package br.com.roomflow.usuarios_ms.controller;

import br.com.roomflow.usuarios_ms.IntegrationTestBase;
import br.com.roomflow.usuarios_ms.dto.TokenDto;
import br.com.roomflow.usuarios_ms.model.Usuario;
import br.com.roomflow.usuarios_ms.repository.UsuarioRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class AutenticacaoIT extends IntegrationTestBase {
    private static final String SENHA = "senha-da-maria";

    @Value("${local.server.port}")
    private int porta;
    @Value("${admin.email}")
    private String adminEmail;
    @Value("${admin.senha}")
    private String adminSenha;
    @Autowired
    private ObjectMapper mapper;
    @Autowired
    private JwtDecoder jwtDecoder;
    @Autowired
    private UsuarioRepository repository;

    private final HttpClient http = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build();

    @DisplayName("Então deve executar com sucesso")
    @Nested
    class Sucesso {
        @DisplayName("Dado um cadastro novo, o login emite um JWT de USER com o id no sub e a senha fica gravada como hash BCrypt")
        @Test
        void cadastroELoginEmitemJwtDeUser() throws Exception {
            String email = novoEmail();
            Long id = cadastrar(email);

            TokenDto token = logar(email, SENHA);

            assertFalse(token.accessToken().isBlank());
            assertEquals("Bearer", token.tokenType());
            assertEquals(3600L, token.expiresIn());
            Jwt jwt = jwtDecoder.decode(token.accessToken());
            assertEquals(String.valueOf(id), jwt.getSubject());
            assertEquals("USER", jwt.getClaimAsString("perfil"));

            Usuario usuario = repository.findByEmailAndAtivoTrue(email).orElseThrow();
            assertNotEquals(SENHA, usuario.getSenhaHash());
            assertTrue(usuario.getSenhaHash().startsWith("$2"), "a senha deveria estar com hash BCrypt");
        }

        @DisplayName("Dado um USER, então ele consegue ver o próprio cadastro")
        @Test
        void userVeOProprioCadastro() throws Exception {
            String email = novoEmail();
            Long id = cadastrar(email);
            String token = logar(email, SENHA).accessToken();

            HttpResponse<String> resposta = enviar("GET", "/api/v1/usuarios/" + id, token, null);

            assertEquals(200, resposta.statusCode());
            assertTrue(resposta.body().contains(email));
        }

        @DisplayName("Dado o ADMIN criado na subida, então ele lista todos os usuários e vê o cadastro de qualquer um")
        @Test
        void adminAcessaTudo() throws Exception {
            Long idUsuario = cadastrar(novoEmail());
            String tokenAdmin = logar(adminEmail, adminSenha).accessToken();

            assertEquals("ADMIN", jwtDecoder.decode(tokenAdmin).getClaimAsString("perfil"));
            assertEquals(200, enviar("GET", "/api/v1/usuarios", tokenAdmin, null).statusCode());
            assertEquals(200, enviar("GET", "/api/v1/usuarios/" + idUsuario, tokenAdmin, null).statusCode());
        }
    }

    @DisplayName("Então deve falhar")
    @Nested
    class Falha {
        @DisplayName("Dado senha errada ou e-mail desconhecido, então o login responde 401")
        @Test
        void loginComCredenciaisInvalidasResponde401() throws Exception {
            String email = novoEmail();
            cadastrar(email);

            assertEquals(401, enviar("POST", "/api/v1/auth/login", null, credenciais(email, "senha-errada-123")).statusCode());
            assertEquals(401, enviar("POST", "/api/v1/auth/login", null, credenciais(novoEmail(), SENHA)).statusCode());
        }

        @DisplayName("Dado um e-mail já cadastrado, então o segundo cadastro responde 409")
        @Test
        void emailDuplicadoResponde409() throws Exception {
            String email = novoEmail();
            cadastrar(email);

            HttpResponse<String> segundo = enviar("POST", "/api/v1/usuarios", null, cadastro(email));

            assertEquals(409, segundo.statusCode());
        }

        @DisplayName("Dado um USER, então ele não vê o cadastro de outro usuário nem a listagem (403)")
        @Test
        void userNaoAcessaCadastroDeOutro() throws Exception {
            String emailA = novoEmail();
            Long idB = cadastrar(novoEmail());
            cadastrar(emailA);
            String tokenA = logar(emailA, SENHA).accessToken();

            assertEquals(403, enviar("GET", "/api/v1/usuarios/" + idB, tokenA, null).statusCode());
            assertEquals(403, enviar("GET", "/api/v1/usuarios", tokenA, null).statusCode());
        }

        @DisplayName("Dado token ausente, adulterado ou malformado, então a resposta é 401")
        @Test
        void semTokenOuTokenInvalidoResponde401() throws Exception {
            String email = novoEmail();
            Long id = cadastrar(email);
            String valido = logar(email, SENHA).accessToken();
            String adulterado = valido.substring(0, valido.lastIndexOf('.') + 1) + "assinatura-falsa";

            assertEquals(401, enviar("GET", "/api/v1/usuarios/" + id, null, null).statusCode());
            assertEquals(401, enviar("GET", "/api/v1/usuarios/" + id, adulterado, null).statusCode());
            assertEquals(401, enviar("GET", "/api/v1/usuarios/" + id, "isto.nao.eh-um-jwt", null).statusCode());
        }

        @DisplayName("Dado um usuário que se removeu (anonimização), então ele não consegue mais fazer login")
        @Test
        void usuarioRemovidoNaoLogaMais() throws Exception {
            String email = novoEmail();
            Long id = cadastrar(email);
            String token = logar(email, SENHA).accessToken();

            assertEquals(204, enviar("DELETE", "/api/v1/usuarios/" + id, token, null).statusCode());

            assertEquals(401, enviar("POST", "/api/v1/auth/login", null, credenciais(email, SENHA)).statusCode());
        }
    }

    private static String novoEmail() {
        return "usuario-" + UUID.randomUUID() + "@teste.com";
    }

    private static String cadastro(String email) {
        return "{\"nome\":\"Maria\",\"email\":\"%s\",\"senha\":\"%s\"}".formatted(email, SENHA);
    }

    private static String credenciais(String email, String senha) {
        return "{\"email\":\"%s\",\"senha\":\"%s\"}".formatted(email, senha);
    }

    private Long cadastrar(String email) throws Exception {
        HttpResponse<String> resposta = enviar("POST", "/api/v1/usuarios", null, cadastro(email));
        assertEquals(201, resposta.statusCode());
        String location = resposta.headers().firstValue("Location").orElseThrow();
        return Long.parseLong(location.substring(location.lastIndexOf('/') + 1));
    }

    private TokenDto logar(String email, String senha) throws Exception {
        HttpResponse<String> resposta = enviar("POST", "/api/v1/auth/login", null, credenciais(email, senha));
        assertEquals(200, resposta.statusCode());
        return mapper.readValue(resposta.body(), TokenDto.class);
    }

    private HttpResponse<String> enviar(String metodo, String caminho, String token, String corpo) throws Exception {
        HttpRequest.Builder requisicao = HttpRequest.newBuilder(URI.create("http://localhost:" + porta + caminho))
                .header("Content-Type", "application/json")
                .method(metodo, corpo == null
                        ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(corpo));
        if (token != null) {
            requisicao.header("Authorization", "Bearer " + token);
        }
        return http.send(requisicao.build(), HttpResponse.BodyHandlers.ofString());
    }
}