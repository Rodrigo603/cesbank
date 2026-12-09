package br.com.cesbank.cesbank.ui.backend.documentacaobancaria.solicitacaoemissao;

import br.com.cesbank.cesbank.dominio.documentacaobancaria.solicitacaoemissao.ArquivoExpiradoExcecao;
import dev.sauloaraujo.d5.framework.dominio.spi.NaoAutorizadoExcecao;
import java.time.Instant;
import java.util.*;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.*;

@RestControllerAdvice(assignableTypes = SolicitacaoEmissaoControlador.class)
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class DocumentoErroManipulador {
  @ExceptionHandler(Exception.class)
  public ResponseEntity<Map<String, Object>> tratar(Exception erro) {
    String mensagem =
        Optional.ofNullable(erro.getMessage()).orElse("Não foi possível concluir a operação");
    String codigo = "RegraNegocio";
    int status = 500;
    if (erro instanceof NaoAutorizadoExcecao) status = 403;
    else if (erro instanceof NoSuchElementException) status = 404;
    else if (erro instanceof ArquivoExpiradoExcecao) {
      status = 410;
      codigo = "ArquivoExpirado";
    } else if (erro instanceof HttpMessageNotReadableException) status = 400;
    else if (erro instanceof IllegalArgumentException
        || erro instanceof NullPointerException
        || erro instanceof ArithmeticException) status = 422;
    else if (erro instanceof IllegalStateException) status = 409;
    if (mensagem.startsWith("Integração pendente:")) {
      status = 503;
      codigo = "IntegracaoPendente";
    }
    if (erro instanceof DataIntegrityViolationException) {
      status = 409;
      codigo = "ConflitoPersistencia";
      mensagem = "Solicitação duplicada ou conflito de integridade";
    }
    if (status == 500) mensagem = "Falha interna ao processar documento";
    return ResponseEntity.status(status)
        .body(
            Map.of(
                "codigo",
                codigo,
                "titulo",
                "Não foi possível concluir a operação",
                "mensagem",
                mensagem,
                "detalhe",
                mensagem,
                "identificadorRequisicao",
                UUID.randomUUID().toString(),
                "dataHora",
                Instant.now().toString()));
  }
}
