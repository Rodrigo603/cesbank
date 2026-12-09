package br.com.cesbank.cesbank.ui.backend.cadastro.solicitacaoaberturaconta;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.DebitoConjuntoPendenteExcecao;
import java.util.Map;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class DebitoConjuntoErroManipulador {
  @ExceptionHandler(DebitoConjuntoPendenteExcecao.class)
  public ResponseEntity<Map<String, Object>> pendente(DebitoConjuntoPendenteExcecao erro) {
    return ResponseEntity.status(428)
        .body(
            Map.of(
                "codigo",
                "DebitoConjuntoPendente",
                "mensagem",
                erro.getMessage(),
                "titulo",
                "Débito aguardando aprovação conjunta",
                "detalhe",
                erro.getMessage(),
                "identificadorRequisicao",
                java.util.UUID.randomUUID().toString(),
                "dataHora",
                java.time.Instant.now().toString(),
                "aprovacao",
                erro.getIdentificador()));
  }
}
