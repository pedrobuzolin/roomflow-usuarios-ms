package br.com.roomflow.usuarios_ms.model;

import br.com.roomflow.usuarios_ms.exception.ValidacaoException;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.regex.Pattern;

@Entity
@Table(name="usuarios")
@NoArgsConstructor
@Getter
public class Usuario {
    @Id
    @GeneratedValue(strategy= GenerationType.IDENTITY)
    private Long id;
    private String nome;
    private String email;
    private boolean ativo;
    private String senhaHash;
    @Enumerated(EnumType.STRING)
    private Perfil perfil;
    private Long githubId;

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)*\\.[a-zA-Z]{2,}$");

    public Usuario(String nome, String email, String senha) {
        this(nome, email, senha, Perfil.USER);
    }

    public Usuario(String nome, String email, String senhaHash, Perfil perfil) {
        validarNome(nome);
        validarEmail(email);
        validarSenhaHash(senhaHash);

        this.nome = nome;
        this.email = email;
        this.ativo = true;
        this.perfil = perfil;
        this.senhaHash = senhaHash;
    }

    public static Usuario doGithub(Long githubId, String nome, String email) {
        if (githubId == null) {
            throw new ValidacaoException("Id do GitHub obrigatório!");
        }
        Usuario usuario = new Usuario();
        usuario.validarNome(nome);
        usuario.validarEmail(email);

        usuario.githubId = githubId;
        usuario.nome = nome;
        usuario.email = email;
        usuario.perfil = Perfil.USER;
        usuario.ativo = true;
        return usuario;
    }

    public void atualizarDados(String nome, String email) {
        validarNome(nome);
        validarEmail(email);

        this.nome = nome;
        this.email = email;
    }

    public void anonimizar() {
        this.nome = "Usuario Removido";
        this.email = "usuario" + this.id + "@email.local";
        this.ativo = false;
    }

    private void validarNome(String nome) {
        if (nome == null || nome.isBlank()) {
            throw new ValidacaoException("Nome de usuário obrigatório!");
        }
    }

    private void validarEmail(String email) {
        if (email == null || email.isBlank()) {
            throw new ValidacaoException("E-mail do usuário obrigatório!");
        }
        if (!EMAIL_PATTERN.matcher(email).matches()) {
            throw new ValidacaoException("E-mail inválido!");
        }
    }

    private void validarSenhaHash(String senhaHash) {
        if (senhaHash == null || senhaHash.isBlank()) {
            throw new ValidacaoException("Senha obrigatória!");
        }
    }
}
