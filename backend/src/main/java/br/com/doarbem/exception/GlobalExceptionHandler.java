package br.com.doarbem.exception;

import java.time.LocalDateTime;

import br.com.doarbem.dto.ApiErroDTO;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErroDTO> tratarValidacao(
            MethodArgumentNotValidException ex) {

        String mensagem = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(erro -> erro.getDefaultMessage())
                .filter(msg -> msg != null)
                .distinct()
                .findFirst()
                .orElse("Dados de cadastro inválidos.");

        return criarResposta(
            HttpStatus.BAD_REQUEST,
            mensagem
        );
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiErroDTO> tratarRegraNegocio(
            IllegalArgumentException ex) {

        return criarResposta(
            HttpStatus.BAD_REQUEST,
            ex.getMessage()
        );
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiErroDTO> tratarIntegridade(
            DataIntegrityViolationException ex) {

        return criarResposta(
            HttpStatus.CONFLICT,
            "Não foi possível concluir a operação. O e-mail ou documento já está cadastrado."
        );
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ApiErroDTO> tratarFalhaAutenticacao(
        AuthenticationException ex) {

        return criarResposta(
            HttpStatus.UNAUTHORIZED,
            "E-mail ou senha inválidos."
        );
    }

    private ResponseEntity<ApiErroDTO> criarResposta(
            HttpStatus status, String mensagem) {

        ApiErroDTO erro = new ApiErroDTO(
            LocalDateTime.now(),
            status.value(),
            status.getReasonPhrase(),
            mensagem
        );

        return ResponseEntity.status(status).body(erro);
    }

    @ExceptionHandler (RecursoNaoEncontradoException.class)
    public ResponseEntity<ApiErroDTO> tratarRecursoNaoEncontrado(
            RecursoNaoEncontradoException ex) {

        return criarResposta(
            HttpStatus.NOT_FOUND,
            ex.getMessage()
        );
    }

    @ExceptionHandler (ConflitoException.class)
    public ResponseEntity<ApiErroDTO> tratarConflito(
            ConflitoException ex) {

        return criarResposta(
            HttpStatus.CONFLICT,
            ex.getMessage()
        );
    }

    @ExceptionHandler (HttpMessageNotReadableException.class)
    public ResponseEntity<ApiErroDTO> tratarCorpoInvalido(
            HttpMessageNotReadableException ex) {

        return criarResposta(
            HttpStatus.BAD_REQUEST,
            "A requisição possui campo não permitido."
        );
    }
}
