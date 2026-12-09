package br.com.cesbank.cesbank.ui.backend.operacoesbancarias.transferencia;

import br.com.cesbank.cesbank.ui.backend.operacoesbancarias.contabancaria.ContaBancariaControlador;
import dev.sauloaraujo.d5.framework.dominio.spi.NaoAutorizadoExcecao;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.util.*;
import java.util.regex.Pattern;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.*;

@RestControllerAdvice(
    assignableTypes = {TransferenciaControlador.class, ContaBancariaControlador.class})
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class TransferenciaErroManipulador {
  public static final String ATRIBUTO_ID_REQUISICAO = "cesbank.transferencia.idRequisicao";
  private static final Pattern CODIGO = Pattern.compile("^([A-Z][A-Za-z]+): (.*)$");

  @ExceptionHandler(Exception.class)
  public ResponseEntity<Map<String, Object>> tratar(
      Exception erro, HttpServletRequest requisicao) {
    var mensagem =
        Optional.ofNullable(erro.getMessage()).orElse("Não foi possível concluir a operação");
    int status = 500;
    String codigo = "RegraNegocio";
    if (erro instanceof NaoAutorizadoExcecao) status = 403;
    else if (erro instanceof NoSuchElementException) status = 404;
    else if (erro instanceof HttpMessageNotReadableException) status = 400;
    else if (erro instanceof IllegalArgumentException || erro instanceof NullPointerException)
      status = 422;
    else if (erro instanceof IllegalStateException) status = 409;
    if (mensagem.startsWith("Integração pendente:")) {
      status = 503;
      codigo = "IntegracaoPendente";
    }
    var comCodigo = CODIGO.matcher(mensagem);
    if (comCodigo.matches()) {
      codigo = comCodigo.group(1);
      mensagem = comCodigo.group(2);
    }
    if (erro instanceof DataIntegrityViolationException) {
      status = 409;
      codigo = "RequisicaoDuplicada";
      mensagem = "O identificador de requisição já foi processado";
    }
    if (status == 400) mensagem = "Requisição em formato inválido";
    if (status == 500) mensagem = "Falha interna ao processar a operação";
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
                identificadorRequisicao(requisicao),
                "dataHora",
                Instant.now().toString()));
  }

  private static String identificadorRequisicao(HttpServletRequest requisicao) {
    return requisicao.getAttribute(ATRIBUTO_ID_REQUISICAO) instanceof String id
        ? id
        : UUID.randomUUID().toString();
  }
}
