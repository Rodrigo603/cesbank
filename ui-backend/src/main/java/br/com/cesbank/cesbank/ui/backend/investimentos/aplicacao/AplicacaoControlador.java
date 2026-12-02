package br.com.cesbank.cesbank.ui.backend.investimentos.aplicacao;

import br.com.cesbank.cesbank.aplicacao.investimentos.aplicacao.*;
import br.com.cesbank.cesbank.aplicacao.investimentos.produtoinvestimento.*;
import br.com.cesbank.cesbank.aplicacao.operacoesbancarias.contabancaria.*;
import br.com.cesbank.cesbank.dominio.investimentos.aplicacao.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.Dinheiro;
import dev.sauloaraujo.d5.framework.dominio.spi.NaoAutorizadoExcecao;
import dev.sauloaraujo.d5.framework.ui.*;
import java.time.Instant;
import java.util.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(Backend.PREFIXO + "investimentos/aplicacao")
public class AplicacaoControlador
    extends AgregadoControladorAbstrato<
        AplicacaoIdentificador,
        Aplicacao,
        AplicacaoAutorizacoes,
        AplicacaoProjecao,
        AplicacaoConsulta> {
  private final AplicacaoServico dominio;
  private final AplicacaoAplicacaoServico aplicacao;
  private final ContaBancariaAplicacaoServico contas;
  private final ProdutoInvestimentoAplicacaoServico produtos;

  public AplicacaoControlador(
      AplicacaoServico dominio,
      AplicacaoAplicacaoServico aplicacao,
      ContaBancariaAplicacaoServico contas,
      ProdutoInvestimentoAplicacaoServico produtos) {
    super(dominio, aplicacao);
    this.dominio = Objects.requireNonNull(dominio);
    this.aplicacao = Objects.requireNonNull(aplicacao);
    this.contas = Objects.requireNonNull(contas);
    this.produtos = Objects.requireNonNull(produtos);
  }

  @Override
  @GetMapping("inclusao")
  public Object inclusao() {
    var autorizacoes = dominio.criarAutorizacoes(Optional.empty());
    if (!autorizacoes.getAplicar()) throw new NaoAutorizadoExcecao("Ação não autorizada");
    return Map.of(
        "contas",
        contas.pesquisar(
            new ContaBancariaConsulta(
                Optional.empty(), Optional.empty(), Optional.empty(), Optional.of(100))),
        "produtos",
        produtos.pesquisar(
            new ProdutoInvestimentoConsulta(
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.of(100),
                Optional.of(true))),
        "autorizacoes",
        autorizacoes);
  }

  @PostMapping("aplicar")
  public Map<String, String> aplicar(@RequestBody PedidoAplicacao pedido) {
    var a = dominio.aplicar(pedido, Instant.now());
    return Map.of("identificador", a.getIdentificador().orElseThrow().toString());
  }

  @GetMapping("posicao")
  public PosicaoInvestimento posicao() {
    return aplicacao.posicao();
  }

  @GetMapping("mercado")
  public PainelMercado mercado() {
    var codigos =
        produtos
            .pesquisar(
                new ProdutoInvestimentoConsulta(
                    Optional.empty(),
                    Optional.empty(),
                    Optional.empty(),
                    Optional.of(100),
                    Optional.of(true)))
            .getProjecoes()
            .stream()
            .map(ProdutoInvestimentoProjecao::codigoNegociacao)
            .flatMap(Optional::stream)
            .distinct()
            .toList();
    return aplicacao.mercado(codigos, Instant.now());
  }

  @GetMapping("{identificador}/visualizacao")
  public Map<String, Object> visualizacao(@PathVariable AplicacaoIdentificador identificador) {
    var agora = Instant.now();
    var a = dominio.consultar(identificador, agora);
    var recurso = new LinkedHashMap<String, Object>();
    recurso.put("identificador", identificador.toString());
    recurso.put("produto", a.getProduto().toString());
    recurso.put("tipoAtivo", a.getTipoAtivo().name());
    recurso.put("situacao", a.getSituacao().name());
    recurso.put("dataAplicacao", a.getDataAplicacao().toString());
    recurso.put("apuradoAte", a.getApuradoAte().toString());
    recurso.put("carenciaAte", a.getCarenciaAte().map(Object::toString).orElse(null));
    recurso.put(
        "tipoRentabilidade", a.getRentabilidade().map(r -> r.tipo().name()).orElse(null));
    recurso.put("taxa", a.getRentabilidade().map(r -> r.taxa().toPlainString()).orElse(null));
    recurso.put("valorAplicado", a.getValorAplicado().formatado());
    recurso.put("saldo", a.getSaldo().formatado());
    recurso.put("codigoNegociacao", a.getCodigoNegociacao().orElse(null));
    recurso.put("quantidade", a.getQuantidade());
    recurso.put("precoMedio", a.isRendaFixa() ? null : a.getPrecoMedio().formatado());
    recurso.put("cotacao", dominio.cotacaoAtual(a).map(Dinheiro::formatado).orElse(null));
    recurso.put(
        "resgates",
        a.getResgates().stream()
            .map(
                r ->
                    Map.of(
                        "data", r.data().toString(),
                        "valorBruto", r.valorBruto().formatado(),
                        "impostoRenda", r.impostoRenda().formatado(),
                        "iof", r.iof().formatado(),
                        "custos", r.custos().formatado(),
                        "valorLiquido", r.valorLiquido().formatado(),
                        "quantidade", r.quantidade()))
            .toList());
    return recurso;
  }

  @PostMapping("{identificador}/simular-resgate")
  public Map<String, Object> simularResgate(
      @PathVariable AplicacaoIdentificador identificador, @RequestBody PedidoResgate pedido) {
    return recurso(dominio.simularResgate(identificador, pedido, Instant.now()));
  }

  @PostMapping("{identificador}/resgatar")
  public Map<String, Object> resgatar(
      @PathVariable AplicacaoIdentificador identificador, @RequestBody PedidoResgate pedido) {
    return recurso(dominio.resgatar(identificador, pedido, Instant.now()));
  }

  private static Map<String, Object> recurso(SimulacaoResgate s) {
    var recurso = new LinkedHashMap<String, Object>();
    recurso.put("data", s.data().toString());
    recurso.put("valorBruto", s.valorBruto().formatado());
    recurso.put("principal", s.principal().formatado());
    recurso.put("resultado", s.resultado().toPlainString());
    recurso.put("impostoRenda", s.impostoRenda().formatado());
    recurso.put("iof", s.iof().formatado());
    recurso.put("custos", s.custos().formatado());
    recurso.put("valorLiquido", s.valorLiquido().formatado());
    recurso.put("diasDecorridos", s.diasDecorridos());
    recurso.put("aliquotaIr", s.aliquotaIr().toPlainString());
    recurso.put("aliquotaIof", s.aliquotaIof().toPlainString());
    recurso.put("quantidade", s.quantidade());
    return recurso;
  }
}
