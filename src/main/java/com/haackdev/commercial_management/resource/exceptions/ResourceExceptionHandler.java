package com.haackdev.commercial_management.resource.exceptions;

import com.haackdev.commercial_management.service.exceptions.DatabaseException;
import com.haackdev.commercial_management.service.exceptions.ResourceNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.core.PropertyReferenceException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

import java.time.Instant;

@ControllerAdvice
public class ResourceExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<StandardError> resourceNotFound(ResourceNotFoundException e, HttpServletRequest request) {
        String error = "Recurso não encontrado";
        HttpStatus status = HttpStatus.NOT_FOUND; //Retorna código 404
        StandardError err = new StandardError(Instant.now(), status.value(), error, e.getMessage(), request.getRequestURI());
        return ResponseEntity.status(status).body(err);
    }

    @ExceptionHandler(DatabaseException.class)
    public ResponseEntity<StandardError> databaseException(DatabaseException e, HttpServletRequest request) {
        String error = "Violação de integridade no banco de dados";
        HttpStatus status = HttpStatus.BAD_REQUEST; //Retorna código 400
        StandardError err = new StandardError(Instant.now(), status.value(), error, e.getMessage(), request.getRequestURI());
        return ResponseEntity.status(status).body(err);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<StandardError> dataIntegrityViolation(DataIntegrityViolationException e, HttpServletRequest request) {
        String error = "Violação de integridade de dados";
        HttpStatus status = HttpStatus.BAD_REQUEST; //Retorna código 400
        String message = "Erro ao processar a requisição. Verifique se os dados enviados já existem no sistema.";
        StandardError err = new StandardError(Instant.now(), status.value(), error, message, request.getRequestURI());
        return ResponseEntity.status(status).body(err);
    }

    @ExceptionHandler(PropertyReferenceException.class)
    public ResponseEntity<StandardError> invalidSort(PropertyReferenceException e, HttpServletRequest request) {
        String error = "Ordenação inválida";
        HttpStatus status = HttpStatus.BAD_REQUEST; //Retorna código 400
        // Ex.: ?sort=campoQueNaoExiste. Sem este handler, cairia no genérico e viraria 500
        String message = "Não é possível ordenar pelo campo '" + e.getPropertyName() + "'";
        StandardError err = new StandardError(Instant.now(), status.value(), error, message, request.getRequestURI());
        return ResponseEntity.status(status).body(err);
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<StandardError> authentication(AuthenticationException e, HttpServletRequest request) {
        String error = "Não autorizado";
        HttpStatus status = HttpStatus.UNAUTHORIZED; //Retorna código 401
        // Mensagem genérica de propósito: não revela se o email existe ou se a senha está errada
        String message = "Email ou senha inválidos";
        StandardError err = new StandardError(Instant.now(), status.value(), error, message, request.getRequestURI());
        return ResponseEntity.status(status).body(err);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ValidationError> validation(MethodArgumentNotValidException e, HttpServletRequest request) {
        HttpStatus status = HttpStatus.UNPROCESSABLE_ENTITY; // Retorna código 422
        ValidationError err = new ValidationError(Instant.now(), status.value(), "Erro de validação", "Um ou mais campos estão inválidos", request.getRequestURI());
        
        for (FieldError f : e.getBindingResult().getFieldErrors()) {
            // Falha de conversão (ex.: data em outro formato num filtro): a mensagem padrão expõe classes Java
            String message = f.isBindingFailure()
                    ? "Valor inválido: '" + f.getRejectedValue() + "'"
                    : f.getDefaultMessage();
            err.addError(f.getField(), message);
        }
        
        return ResponseEntity.status(status).body(err);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<StandardError> genericException(Exception e, HttpServletRequest request) {
        String error = "Erro interno no servidor";
        HttpStatus status = HttpStatus.INTERNAL_SERVER_ERROR;
        StandardError err = new StandardError(Instant.now(), status.value(), error, e.getMessage(), request.getRequestURI());
        return ResponseEntity.status(status).body(err);
    }
}
