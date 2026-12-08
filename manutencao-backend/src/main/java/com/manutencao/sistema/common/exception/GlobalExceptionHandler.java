package com.manutencao.sistema.common.exception;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.server.ResponseStatusException;

/**
 * Converte qualquer exceção da API no formato único ApiError, para todos os controllers.
 * Antes, parte destes handlers ficava num OrdemServicoExceptionHandler restrito a alguns
 * controllers, e o login (401/429) respondia no formato padrão do Spring.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    // nome da constraint/índice do banco -> mensagem amigável
    private static final Map<String, String> MENSAGENS_DE_RESTRICAO = Map.of(
            "uq_setor_nome", "Já existe um setor com este nome.",
            "uq_equip_patrimonio", "Já existe um equipamento com este patrimônio.",
            "uq_equip_serie", "Já existe um equipamento com este número de série para a mesma marca.",
            "uq_usuario_email", "Já existe um usuário com este e-mail.");

    @ExceptionHandler(RecursoNaoEncontradoException.class)
    public ResponseEntity<ApiError> naoEncontrado(RecursoNaoEncontradoException ex, HttpServletRequest req) {
        return resposta(HttpStatus.NOT_FOUND, ex.getMessage(), req, List.of());
    }

    @ExceptionHandler(ConflitoException.class)
    public ResponseEntity<ApiError> conflito(ConflitoException ex, HttpServletRequest req) {
        return resposta(HttpStatus.CONFLICT, ex.getMessage(), req, List.of());
    }

    @ExceptionHandler(RegraNegocioException.class)
    public ResponseEntity<ApiError> regraNegocio(RegraNegocioException ex, HttpServletRequest req) {
        return resposta(HttpStatus.UNPROCESSABLE_ENTITY, ex.getMessage(), req, List.of());
    }

    /** 401, 403 e 429 lançados pelos services e pelo login, com a mensagem informada. */
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ApiError> status(ResponseStatusException ex, HttpServletRequest req) {
        return resposta(ex.getStatusCode(), ex.getReason(), req, List.of());
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiError> arquivoMuitoGrande(HttpServletRequest req) {
        return resposta(
                HttpStatus.PAYLOAD_TOO_LARGE,
                "A foto excede o limite de 2 MB. Reduza o tamanho do arquivo e tente novamente.",
                req,
                List.of()
        );
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> validacao(MethodArgumentNotValidException ex, HttpServletRequest req) {
        List<ApiError.CampoInvalido> campos = ex.getBindingResult().getFieldErrors().stream()
                .map(e -> new ApiError.CampoInvalido(e.getField(), e.getDefaultMessage()))
                .toList();
        return resposta(HttpStatus.BAD_REQUEST, "Dados inválidos. Verifique os campos informados.", req, campos);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> jsonInvalido(HttpServletRequest req) {
        return resposta(HttpStatus.BAD_REQUEST,
                "JSON inválido. Verifique os tipos dos campos e os valores permitidos.", req, List.of());
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiError> parametroInvalido(HttpServletRequest req) {
        return resposta(HttpStatus.BAD_REQUEST,
                "Parâmetro inválido. Confira IDs, datas e valores permitidos.", req, List.of());
    }

    /** Duas gravações simultâneas no mesmo registro com @Version (OS, agendamento). */
    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ResponseEntity<ApiError> concorrencia(HttpServletRequest req) {
        return resposta(HttpStatus.CONFLICT,
                "O registro foi alterado por outra pessoa. Consulte novamente antes de salvar.", req, List.of());
    }

    /** Rede de segurança: a constraint do banco é a palavra final sobre duplicidade. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiError> integridade(DataIntegrityViolationException ex, HttpServletRequest req) {
        String detalhe = ex.getMostSpecificCause().getMessage();
        String mensagem = "Operação viola uma regra de integridade dos dados.";
        if (detalhe != null) {
            for (var restricao : MENSAGENS_DE_RESTRICAO.entrySet()) {
                if (detalhe.contains(restricao.getKey())) {
                    mensagem = restricao.getValue();
                    break;
                }
            }
        }
        return resposta(HttpStatus.CONFLICT, mensagem, req, List.of());
    }

    private ResponseEntity<ApiError> resposta(HttpStatusCode status, String mensagem, HttpServletRequest req,
                                              List<ApiError.CampoInvalido> campos) {
        return ResponseEntity.status(status)
                .body(ApiError.de(status, mensagem, req.getRequestURI(), campos));
    }
}
