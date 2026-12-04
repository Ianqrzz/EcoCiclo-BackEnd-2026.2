package br.com.ifba.ecociclo.infraestructure.exception;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class RegraNegocioExceptionHandler {

    @ExceptionHandler(RegraNegocioException.class)
    public ResponseEntity<ErroResponseDTO> tratar(RegraNegocioException ex) {
        return ResponseEntity.status(ex.getStatus())
                .body(new ErroResponseDTO(ex.getErro(), ex.getMessage()));
    }
}
