package br.com.cesbank.cesbank.ui.backend.agendamentos.agendamento;

import java.time.Instant;
import java.util.*;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.*;

@RestControllerAdvice(assignableTypes = AgendamentoControlador.class)
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class AgendamentoErroManipulador {
  @ExceptionHandler(Exception.class)
  public ResponseEntity<Map<String, Object>> tratar(Exception erro) {
    String mensagem = Optional.ofNullable(erro.getMessage()).orElse("Não foi possível concluir");
    int status =
        erro instanceof dev.sauloaraujo.d5.framework.dominio.spi.NaoAutorizadoExcecao
            ? 403
            : erro instanceof NoSuchElementException
                ? 404
                : erro instanceof HttpMessageNotReadableException
                    ? 400
                    : erro instanceof IllegalArgumentException
                            || erro instanceof ArithmeticException
                            || erro instanceof NullPointerException
                        ? 422
                        : erro instanceof IllegalStateException
                                || erro
                                    instanceof
                                    org.springframework.dao.DataIntegrityViolationException
                            ? 409
                            : 500;
    String codigo = "RegraNegocio";
    if (mensagem.startsWith("Integração pendente:")) {
      status = 503;
      codigo = "IntegracaoPendente";
    }
    if (erro instanceof org.springframework.dao.DataIntegrityViolationException) {
      mensagem = "Registro duplicado ou conflito de integridade";
      codigo = "ConflitoPersistencia";
    }
    if (status == 500) mensagem = "Falha interna ao processar agendamento";
    return ResponseEntity.status(status)
        .body(
            Map.of(
                "codigo",
                codigo,
                "titulo",
                "Não foi possível concluir a operação",
                "detalhe",
                mensagem,
                "mensagem",
                mensagem,
                "identificadorRequisicao",
                UUID.randomUUID().toString(),
                "dataHora",
                Instant.now().toString()));
  }
}
