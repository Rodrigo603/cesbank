package br.com.cesbank.cesbank.ui.backend.operacoesbancarias.transferencia;

import br.com.cesbank.cesbank.aplicacao.operacoesbancarias.contabancaria.*;
import br.com.cesbank.cesbank.aplicacao.operacoesbancarias.transferencia.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.*;
import dev.sauloaraujo.d5.framework.dominio.spi.NaoAutorizadoExcecao;
import dev.sauloaraujo.d5.framework.ui.*;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.util.*;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(Backend.PREFIXO + "operacoesbancarias/transferencia")
public class TransferenciaControlador
    extends AgregadoControladorAbstrato<
        IdentificadorPontaAPonta,
        Transferencia,
        TransferenciaAutorizacoes,
        TransferenciaProjecao,
        TransferenciaConsulta> {
  private final TransferenciaServico dominio;
  private final ContaBancariaAplicacaoServico contas;

  public TransferenciaControlador(
      TransferenciaServico dominio,
      TransferenciaAplicacaoServico aplicacao,
      ContaBancariaAplicacaoServico contas) {
    super(dominio, aplicacao);
    this.dominio = Objects.requireNonNull(dominio);
    this.contas = Objects.requireNonNull(contas);
  }

  public record PedidoPrevia(ContaBancariaIdentificador contaOrigem, DestinoTransferencia destino) {
    public PedidoPrevia {
      Objects.requireNonNull(contaOrigem);
      Objects.requireNonNull(destino);
    }
  }

  @Override
  @GetMapping("inclusao")
  public Object inclusao() {
    var autorizacoes = dominio.criarAutorizacoes(Optional.empty());
    if (!autorizacoes.getTransferir()) throw new NaoAutorizadoExcecao("Ação não autorizada");
    var tetos = LimitesTransferencia.maximos();
    return Map.of(
        "contas",
        contas.pesquisar(
            new ContaBancariaConsulta(
                Optional.empty(), Optional.empty(), Optional.empty(), Optional.of(100))),
        "tiposChave",
        TipoChavePix.values(),
        "formas",
        FormaDestino.values(),
        "tetos",
        Map.of(
            "diario", tetos.diario().formatado(),
            "porTransacao", tetos.porTransacao().formatado(),
            "noturno", tetos.noturno().formatado()),
        "autorizacoes",
        autorizacoes);
  }

  @PostMapping("previsualizar")
  public PreviaTransferencia previsualizar(@RequestBody PedidoPrevia pedido) {
    return dominio.previsualizar(pedido.contaOrigem(), pedido.destino());
  }

  @PostMapping("transferir")
  public ResponseEntity<Map<String, Object>> transferir(
      @RequestBody PedidoTransferencia pedido, HttpServletRequest requisicao) {
    requisicao.setAttribute(
        TransferenciaErroManipulador.ATRIBUTO_ID_REQUISICAO, pedido.idRequisicao().toString());
    var t = dominio.transferir(pedido, Instant.now());
    var identificador = t.getIdentificador().orElseThrow().toString();
    if (t.getSituacao() != SituacaoTransacao.REJEITADA)
      return ResponseEntity.ok(
          Map.of("identificador", identificador, "situacao", t.getSituacao().name()));
    var recusa = t.getRecusa().orElseThrow();
    return ResponseEntity.status(422)
        .body(
            Map.of(
                "codigo", recusa.getCodigo(),
                "titulo", "Transferência rejeitada",
                "detalhe", recusa.getDescricao(),
                "mensagem", recusa.getDescricao(),
                "identificadorRequisicao", t.getIdRequisicao().toString(),
                "dataHora", Instant.now().toString(),
                "identificador", identificador,
                "situacao", t.getSituacao().name()));
  }

  @GetMapping("{identificador}/visualizacao")
  public Map<String, Object> visualizacao(@PathVariable IdentificadorPontaAPonta identificador) {
    var t = dominio.buscar(identificador);
    var recurso = new LinkedHashMap<String, Object>();
    recurso.put("identificador", identificador.toString());
    recurso.put("idRequisicao", t.getIdRequisicao().toString());
    recurso.put("situacao", t.getSituacao().name());
    recurso.put("valor", t.getValor().formatado());
    recurso.put("moeda", t.getValor().moeda());
    recurso.put("criadaEm", t.getCriadaEm().toString());
    recurso.put("forma", t.getDestino().forma().name());
    recurso.put("codigoRejeicao", t.getRecusa().map(RecusaMovimentacao::getCodigo).orElse(null));
    recurso.put("motivoDevolucao", t.getMotivoDevolucao().map(Enum::name).orElse(null));
    recurso.put(
        "historico",
        t.getHistorico().stream()
            .map(
                h ->
                    Map.of("situacao", h.situacao().name(), "instante", h.instante().toString()))
            .toList());
    recurso.put("comprovante", t.getComprovante().map(this::comprovante).orElse(null));
    return recurso;
  }

  private Map<String, Object> comprovante(Comprovante c) {
    return Map.of(
        "identificador", c.identificador().toString(),
        "dataHora", c.dataHora().toString(),
        "valor", c.valor().formatado(),
        "moeda", c.valor().moeda(),
        "forma", c.forma().name(),
        "pagador", c.pagador(),
        "recebedor", c.recebedor());
  }
}
