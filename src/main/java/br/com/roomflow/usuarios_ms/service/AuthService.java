package br.com.roomflow.usuarios_ms.service;

import br.com.roomflow.usuarios_ms.dto.LoginDto;
import br.com.roomflow.usuarios_ms.dto.TokenDto;
import br.com.roomflow.usuarios_ms.exception.CredenciaisInvalidasException;
import br.com.roomflow.usuarios_ms.model.Usuario;
import br.com.roomflow.usuarios_ms.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {
    private final UsuarioRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;

    @Transactional(readOnly = true)
    public TokenDto login(LoginDto dto) {
        Usuario usuario = repository.findByEmailAndAtivoTrue(dto.email())
                .filter(u -> passwordEncoder.matches(dto.senha(), u.getSenhaHash()))
                .orElseThrow(CredenciaisInvalidasException::new);

        return tokenService.gerarToken(usuario);
    }
}
