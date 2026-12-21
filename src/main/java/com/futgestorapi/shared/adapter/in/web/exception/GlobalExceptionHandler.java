package com.futgestorapi.shared.adapter.in.web.exception;

import com.futgestorapi.shared.domain.exception.BusinessRuleException;
import com.futgestorapi.shared.domain.exception.ConflictException;
import com.futgestorapi.shared.domain.exception.ForbiddenException;
import com.futgestorapi.shared.domain.exception.NotFoundException;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.time.format.DateTimeParseException;
import java.util.Map;

/**
 * Único ponto de tradução de exceções em respostas HTTP (RFC 9457, ProblemDetail).
 * Os erros padrão do Spring MVC (método não permitido, corpo ilegível, rota inexistente etc.)
 * já são tratados pela classe-mãe.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException exception,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST, "Há campos inválidos na requisição.");
        problem.setTitle("Requisição inválida");
        problem.setProperty("code", "VALIDATION_ERROR");
        problem.setProperty("errors", exception.getBindingResult().getFieldErrors().stream()
                .map(error -> Map.of(
                        "field", error.getField(),
                        "message", error.getDefaultMessage() == null ? "Valor inválido." : error.getDefaultMessage()))
                .toList());
        return ResponseEntity.badRequest().body(problem);
    }

    @ExceptionHandler(NotFoundException.class)
    public ProblemDetail handleNotFound(NotFoundException exception) {
        return problem(HttpStatus.NOT_FOUND, "Recurso não encontrado", exception.getMessage(), exception.code());
    }

    @ExceptionHandler(ConflictException.class)
    public ProblemDetail handleConflict(ConflictException exception) {
        return problem(HttpStatus.CONFLICT, "Conflito", exception.getMessage(), exception.code());
    }

    @ExceptionHandler(BusinessRuleException.class)
    public ProblemDetail handleBusinessRule(BusinessRuleException exception) {
        return problem(HttpStatus.UNPROCESSABLE_CONTENT, "Regra de negócio violada",
                exception.getMessage(), exception.code());
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ProblemDetail handleConstraintViolation(ConstraintViolationException exception) {
        return problem(HttpStatus.BAD_REQUEST, "Dados inválidos",
                "Um ou mais campos são inválidos.", "VALIDATION_ERROR");
    }

    @ExceptionHandler(DateTimeParseException.class)
    public ProblemDetail handleUnparseableDate(DateTimeParseException exception) {
        return problem(HttpStatus.BAD_REQUEST, "Dados inválidos",
                "Valor de data ou mês inválido.", "VALIDATION_ERROR");
    }

    @ExceptionHandler(AuthenticationException.class)
    public ProblemDetail handleAuthentication(AuthenticationException exception) {
        return problem(HttpStatus.UNAUTHORIZED, "Não autenticado",
                "Autenticação necessária.", "UNAUTHENTICATED");
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ProblemDetail handleAccessDenied(AccessDeniedException exception) {
        return problem(HttpStatus.FORBIDDEN, "Acesso negado",
                "Você não tem permissão para esta operação.", "ACCESS_DENIED");
    }

    @ExceptionHandler(ForbiddenException.class)
    public ProblemDetail handleForbidden(ForbiddenException exception) {
        return problem(HttpStatus.FORBIDDEN, "Acesso negado", exception.getMessage(), exception.code());
    }

    /**
     * Violação de unicidade ou integridade vinda do banco, por exemplo, dois estornos simultâneos do mesmo
     * lançamento: a operação é descartada por inteiro e o cliente pode tentar de novo.
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail handleDataIntegrity(DataIntegrityViolationException exception) {
        LOG.warn("Violação de integridade no banco: {}", exception.getClass().getSimpleName());
        return problem(HttpStatus.CONFLICT, "Conflito",
                "A operação conflita com o estado atual dos dados. Atualize e tente novamente.",
                "DATA_CONFLICT");
    }

    /**
     * Rede de segurança: registra o erro no log e nunca devolve detalhes internos ao cliente.
     */
    @ExceptionHandler(Exception.class)
    public ProblemDetail handleUnexpected(Exception exception) {
        LOG.error("Unhandled exception", exception);
        return problem(HttpStatus.INTERNAL_SERVER_ERROR, "Erro interno",
                "Erro interno. Tente novamente mais tarde.", "INTERNAL_ERROR");
    }

    private static ProblemDetail problem(HttpStatus status, String title, String detail, String code) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        problem.setProperty("code", code);
        return problem;
    }
}
