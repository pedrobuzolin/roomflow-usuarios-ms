package br.com.roomflow.usuarios_ms.config;

import br.com.roomflow.usuarios_ms.model.Perfil;
import br.com.roomflow.usuarios_ms.model.Usuario;
import br.com.roomflow.usuarios_ms.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class AdminInicializador implements ApplicationRunner {
    private final UsuarioRepository repository;
    private final PasswordEncoder passwordEncoder;

    @Value("${admin.email:}")
    private String email;

    @Value("${admin.senha:}")
    private String senha;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (email.isBlank() || senha.isBlank() || repository.existsByEmail(email)) {
            return;
        }
        repository.save(new Usuario("Administrador", email, passwordEncoder.encode(senha), Perfil.ADMIN));
    }
}
