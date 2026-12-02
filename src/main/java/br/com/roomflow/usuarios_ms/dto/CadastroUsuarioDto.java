package br.com.roomflow.usuarios_ms.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CadastroUsuarioDto(@NotBlank
                                 String nome,
                                 @NotBlank
                                 @Email
                                 String email,
                                 @NotBlank
                                 @Size(min = 8, max = 72, message = "A senha deve ter entre 8 e 72 caracteres")
                                 String senha) {
}
