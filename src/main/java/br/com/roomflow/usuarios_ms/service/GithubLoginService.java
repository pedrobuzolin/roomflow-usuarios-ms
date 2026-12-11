package br.com.roomflow.usuarios_ms.service;

import br.com.roomflow.usuarios_ms.dto.TokenDto;
import br.com.roomflow.usuarios_ms.exception.CredenciaisInvalidasException;
import br.com.roomflow.usuarios_ms.model.Usuario;
import br.com.roomflow.usuarios_ms.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class GithubLoginService {
    private static final int TAMANHO_MAXIMO_NOME = 100;

    private final UsuarioRepository repository;
    private final TokenService tokenService;

    @Transactional
    public TokenDto entrar(Long githubId, String login, String nome) {
        Usuario usuario = repository.findByGithubId(githubId)
                .orElseGet(() -> criar(githubId, login, nome));

        if (!usuario.isAtivo()) {
            throw new CredenciaisInvalidasException();
        }

        return tokenService.gerarToken(usuario);
    }

    private Usuario criar(Long githubId, String login, String nome) {
        String email = githubId + "+" + login + "@users.noreply.github.com";
        String nomeFinal = (nome == null || nome.isBlank()) ? login : nome;
        if (nomeFinal.length() > TAMANHO_MAXIMO_NOME) {
            nomeFinal = nomeFinal.substring(0, TAMANHO_MAXIMO_NOME);
        }
        return repository.save(Usuario.doGithub(githubId, nomeFinal, email));
    }
}
