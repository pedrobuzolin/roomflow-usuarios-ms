package br.com.roomflow.usuarios_ms.dto;

public record TokenDto(String accessToken, String tokenType, long expiresIn) {
}
