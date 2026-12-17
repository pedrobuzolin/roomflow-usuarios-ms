package br.com.roomflow.usuarios_ms.controller;

import br.com.roomflow.usuarios_ms.dto.LoginDto;
import br.com.roomflow.usuarios_ms.dto.TokenDto;
import br.com.roomflow.usuarios_ms.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "Autenticação", description = "Login com e-mail e senha. O login com GitHub é feito pelo navegador, em /oauth2/authorization/github.")
public class AuthController {
    private final AuthService service;

    @PostMapping("/login")
    @SecurityRequirements
    @Operation(summary = "Faz login com e-mail e senha",
            description = "Devolve o JWT usado em todos os serviços. Usuário inexistente, inativo ou com senha errada recebem o mesmo 401, para não revelar se o e-mail existe.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Login realizado. O token vale 60 minutos"),
            @ApiResponse(responseCode = "400", description = "E-mail ou senha ausentes ou inválidos"),
            @ApiResponse(responseCode = "401", description = "Credenciais inválidas")
    })
    public ResponseEntity<TokenDto> login(@RequestBody @Valid LoginDto dto) {
        return ResponseEntity.ok(service.login(dto));
    }
}