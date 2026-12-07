package br.com.cesbank.cesbank.ui.backend.favoritos.favorito;

import br.com.cesbank.cesbank.aplicacao.favoritos.favorito.TransferenciaFavoritoServico;
import br.com.cesbank.cesbank.dominio.favoritos.favorito.FavoritoIdentificador;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.ContaBancariaIdentificador;
import dev.sauloaraujo.d5.framework.ui.Backend;
import java.time.Instant;
import java.util.*;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(Backend.PREFIXO + "favoritos/favorito/{identificador}/transferencia")
public class TransferenciaFavoritoControlador {
  private final TransferenciaFavoritoServico servico;

  public TransferenciaFavoritoControlador(TransferenciaFavoritoServico servico) {
    this.servico = Objects.requireNonNull(servico);
  }

  public record PedidoPrevia(ContaBancariaIdentificador contaOrigem) {
    public PedidoPrevia {
      Objects.requireNonNull(contaOrigem);
    }
  }

  @PostMapping("previsualizar")
  public TransferenciaFavoritoServico.Previa previsualizar(
      @PathVariable FavoritoIdentificador identificador, @RequestBody PedidoPrevia pedido) {
    return servico.previsualizar(identificador, pedido.contaOrigem(), Instant.now());
  }

  @PostMapping("confirmar")
  public ResponseEntity<Map<String, Object>> transferir(
      @PathVariable FavoritoIdentificador identificador,
      @RequestBody TransferenciaFavoritoServico.Pedido pedido) {
    var r = servico.transferir(identificador, pedido, Instant.now());
    if (r.invalido())
      return ResponseEntity.unprocessableContent()
          .body(
              Map.of(
                  "invalido",
                  true,
                  "mensagem",
                  "Destino inexistente. Revalide o favorito antes de usar."));
    var t = r.transferencia().orElseThrow();
    var corpo =
        Map.<String, Object>of(
            "identificador",
            t.getIdentificador().orElseThrow().toString(),
            "situacao",
            t.getSituacao().name(),
            "invalido",
            false,
            "mensagem",
            t.getRecusa().map(recusa -> recusa.getDescricao()).orElse("Transferência efetivada"));
    return t.getRecusa().isPresent()
        ? ResponseEntity.unprocessableContent().body(corpo)
        : ResponseEntity.ok(corpo);
  }
}
