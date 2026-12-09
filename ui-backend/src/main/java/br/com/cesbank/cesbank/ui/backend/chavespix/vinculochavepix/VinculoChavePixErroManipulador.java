package br.com.cesbank.cesbank.ui.backend.chavespix.vinculochavepix;

import br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix.ChaveJaExisteExcecao;
import br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix.ConflitoIdempotenciaChavePixExcecao;
import br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix.IntegracaoChavesPixExcecao;
import dev.sauloaraujo.d5.framework.dominio.spi.NaoAutorizadoExcecao;
import java.time.Instant;
import java.util.*;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.*;

@RestControllerAdvice(assignableTypes = VinculoChavePixControlador.class)
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class VinculoChavePixErroManipulador {
  @ExceptionHandler(Exception.class)
  public ResponseEntity<Map<String, Object>> tratar(Exception erro) {
    int status = 500;
    String codigo = "RegraNegocio";
    String mensagem =
        Optional.ofNullable(erro.getMessage()).orElse("Não foi possível concluir a operação");
    if (erro instanceof NaoAutorizadoExcecao) status = 403;
    else if (erro instanceof NoSuchElementException) status = 404;
    else if (erro instanceof HttpMessageNotReadableException) status = 400;
    else if (erro instanceof IllegalArgumentException || erro instanceof NullPointerException)
      status = 422;
    else if (erro instanceof ChaveJaExisteExcecao) {
      status = 409;
      codigo = "ChaveJaExiste";
    } else if (erro instanceof ConflitoIdempotenciaChavePixExcecao) {
      status = 409;
      codigo = "ConflitoIdempotencia";
    } else if (erro instanceof IllegalStateException) status = 409;
    if (mensagem.startsWith("Integração pendente:")) {
      status = 503;
      codigo = "IntegracaoPendente";
    }
    if (erro instanceof DataIntegrityViolationException) {
      status = 409;
      codigo = "ConflitoPersistencia";
      mensagem = "A chave ou o identificador da requisição já está em uso";
    }
      if (erro instanceof IntegracaoChavesPixExcecao) {
        status = 503;
        codigo = "IntegracaoIndisponivel";
        mensagem = "Uma integração necessária está indisponível. Tente novamente.";
      }
    if (status == 500) mensagem = "Falha interna ao processar chave Pix";
    return ResponseEntity.status(status)
        .body(
            Map.of(
                "codigo", codigo,
                "titulo", "Não foi possível concluir a operação",
                "detalhe", mensagem,
                "mensagem", mensagem,
                "identificadorRequisicao", UUID.randomUUID().toString(),
                "dataHora", Instant.now().toString()));
  }
}
