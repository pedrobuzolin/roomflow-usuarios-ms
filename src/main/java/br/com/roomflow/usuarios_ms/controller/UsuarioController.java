package br.com.roomflow.usuarios_ms.controller;

import br.com.roomflow.usuarios_ms.dto.AtualizacaoUsuarioDto;
import br.com.roomflow.usuarios_ms.dto.CadastroUsuarioDto;
import br.com.roomflow.usuarios_ms.dto.UsuarioDto;
import br.com.roomflow.usuarios_ms.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1/usuarios")
@RequiredArgsConstructor
@Tag(name = "Usuários", description = "Cadastro e consulta de usuários. Excluir um usuário anonimiza o cadastro.")
public class UsuarioController {
    private final UsuarioService service;

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Lista os usuários ativos", description = "Somente ADMIN. Ordenados por nome.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Lista de usuários"),
            @ApiResponse(responseCode = "401", description = "Token ausente, inválido ou expirado"),
            @ApiResponse(responseCode = "403", description = "O usuário não é ADMIN")
    })
    public ResponseEntity<List<UsuarioDto>> listarTodosUsuarios() {
        List<UsuarioDto> usuarios = service.buscarTodosUsuarios();
        return ResponseEntity.ok().body(usuarios);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or #id.toString() == authentication.name")
    @Operation(summary = "Busca um usuário por id", description = "ADMIN, ou o próprio usuário. Usuário removido responde 404, como se não existisse.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Usuário encontrado"),
            @ApiResponse(responseCode = "401", description = "Token ausente, inválido ou expirado"),
            @ApiResponse(responseCode = "403", description = "Nem ADMIN nem o próprio usuário"),
            @ApiResponse(responseCode = "404", description = "Usuário inexistente ou removido")
    })
    public ResponseEntity<UsuarioDto> buscarUsuarioPorId(@PathVariable Long id) {
        return ResponseEntity.ok().body(service.buscarUsuarioPorId(id));
    }

    @PostMapping
    @SecurityRequirements
    @Operation(summary = "Cadastra um usuário", description = "Rota pública. O usuário nasce sempre com o perfil USER. A senha deve ter de 8 a 72 caracteres. O id do novo usuário vem no header Location.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Usuário criado"),
            @ApiResponse(responseCode = "400", description = "Dados inválidos"),
            @ApiResponse(responseCode = "409", description = "E-mail já cadastrado")
    })
    public ResponseEntity<Void> cadastrarUsuario(@RequestBody @Valid CadastroUsuarioDto dto,
                                                 @Parameter(hidden = true) UriComponentsBuilder uriBuilder) {
        Long id = service.cadastrar(dto);
        URI location = uriBuilder.path("/api/v1/usuarios/{id}").buildAndExpand(id).toUri();
        return ResponseEntity.created(location).build();
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or #id.toString() == authentication.name")
    @Operation(summary = "Atualiza nome e e-mail", description = "ADMIN, ou o próprio usuário.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Usuário atualizado"),
            @ApiResponse(responseCode = "400", description = "Dados inválidos"),
            @ApiResponse(responseCode = "401", description = "Token ausente, inválido ou expirado"),
            @ApiResponse(responseCode = "403", description = "Nem ADMIN nem o próprio usuário"),
            @ApiResponse(responseCode = "404", description = "Usuário inexistente ou removido"),
            @ApiResponse(responseCode = "409", description = "E-mail já usado por outro usuário")
    })
    public ResponseEntity<Void> atualizarUsuario(@PathVariable Long id, @RequestBody @Valid AtualizacaoUsuarioDto dto) {
        service.atualizar(id, dto);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or #id.toString() == authentication.name")
    @Operation(summary = "Remove (anonimiza) um usuário", description = "ADMIN, ou o próprio usuário. Nome e e-mail são substituídos, o usuário fica inativo e não consegue mais entrar.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Usuário anonimizado"),
            @ApiResponse(responseCode = "401", description = "Token ausente, inválido ou expirado"),
            @ApiResponse(responseCode = "403", description = "Nem ADMIN nem o próprio usuário"),
            @ApiResponse(responseCode = "404", description = "Usuário inexistente ou já removido")
    })
    public ResponseEntity<Void> deletarUsuario(@PathVariable Long id) {
        service.deletar(id);
        return ResponseEntity.noContent().build();
    }
}
