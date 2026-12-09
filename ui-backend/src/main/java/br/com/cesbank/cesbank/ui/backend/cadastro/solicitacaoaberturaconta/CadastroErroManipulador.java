package br.com.cesbank.cesbank.ui.backend.cadastro.solicitacaoaberturaconta;

import java.time.Instant;
import java.util.*;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.*;

@RestControllerAdvice(
    assignableTypes = {
      SolicitacaoAberturaContaControlador.class,
      RevisaoCadastroControlador.class,
      CotitularidadeControlador.class
    })
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class CadastroErroManipulador {
  @ExceptionHandler(Exception.class)
  public ResponseEntity<Map<String, Object>> tratar(Exception erro) {
    String mensagem =
        Optional.ofNullable(erro.getMessage()).orElse("Não foi possível concluir a operação");
    int status =
        erro instanceof org.springframework.dao.DataIntegrityViolationException
            ? 409
            : erro instanceof SecurityException
                ? 403
                : erro instanceof NoSuchElementException
                    ? 404
                    : erro instanceof HttpMessageNotReadableException
                        ? 400
                        : erro instanceof IllegalArgumentException
                                || erro instanceof NullPointerException
                            ? 422
                            : erro instanceof IllegalStateException ? 409 : 500;
    String codigo = "RegraNegocio";
    if (mensagem.startsWith("Integração pendente")) {
      status = 503;
      codigo = "IntegracaoPendente";
    } else if (mensagem.equals("PropostaExpirada")) codigo = "PropostaExpirada";
    else if (mensagem.equals("SaldoInsuficiente")) codigo = "SaldoInsuficiente";
    if (erro instanceof org.springframework.dao.DataIntegrityViolationException) {
      codigo = "ConflitoPersistencia";
      mensagem = "Os dados já foram registrados ou violam uma restrição de integridade.";
    }
    if (status == 500) {
      org.slf4j.LoggerFactory.getLogger(CadastroErroManipulador.class)
          .error("Falha interna no cadastro", erro);
      mensagem = "Falha interna ao processar a solicitação";
    }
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
