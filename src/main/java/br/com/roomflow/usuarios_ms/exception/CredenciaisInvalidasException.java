package br.com.roomflow.usuarios_ms.exception;

public class CredenciaisInvalidasException extends ApiException {
    public CredenciaisInvalidasException() {
        super("Credenciais inválidas!", TipoErro.NAO_AUTENTICADO);
    }
}
