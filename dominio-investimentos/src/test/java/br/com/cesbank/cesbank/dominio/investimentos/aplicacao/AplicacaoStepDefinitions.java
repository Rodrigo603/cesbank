package br.com.cesbank.cesbank.dominio.investimentos.aplicacao;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import br.com.cesbank.cesbank.dominio.investimentos.aplicacao.spi.*;
import br.com.cesbank.cesbank.dominio.investimentos.produtoinvestimento.*;
import br.com.cesbank.cesbank.dominio.investimentos.produtoinvestimento.spi.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.spi.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.lancamentoconta.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.lancamentoconta.spi.ILancamentoContaRepositorio;
import dev.sauloaraujo.d5.framework.dominio.spi.ISegurancaServico;
import io.cucumber.java.pt.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;

public class AplicacaoStepDefinitions {
  final ContaBancariaIdentificador idConta = new ContaBancariaIdentificador("1");
  final ProdutoInvestimentoIdentificador idProduto = new ProdutoInvestimentoIdentificador("10");

  ISegurancaServico seguranca = mock(ISegurancaServico.class);
  IContaBancariaRepositorio contas = mock(IContaBancariaRepositorio.class);
  ILancamentoContaRepositorio lancamentos = mock(ILancamentoContaRepositorio.class);
  IProdutoInvestimentoRepositorio produtos = mock(IProdutoInvestimentoRepositorio.class);
  IAplicacaoRepositorio aplicacoes = mock(IAplicacaoRepositorio.class);
  IIndicadoresConsulta indicadores = mock(IIndicadoresConsulta.class);
  ICotacaoConsulta cotacoes = mock(ICotacaoConsulta.class);
  Map<ProdutoInvestimentoIdentificador, ProdutoInvestimento> catalogo = new HashMap<>();
  Map<AplicacaoIdentificador, Aplicacao> carteira = new LinkedHashMap<>();
  Map<String, Dinheiro> cotacoesVigentes = new HashMap<>();
  List<LancamentoConta> lancados = new ArrayList<>();
  ContaBancaria conta;
  AplicacaoServico servico;
  ProdutoInvestimentoServico produtoServico;
  Aplicacao aplicacao;
  SimulacaoResgate simulacao;
  Dinheiro saldoAntesDoResgate;
  RuntimeException erro;

  static Instant em(String data) {
    return LocalDate.parse(data).atTime(12, 0).atZone(AplicacaoServico.FUSO).toInstant();
  }

  static Aplicacao comIdentificador(Aplicacao a, AplicacaoIdentificador id) {
    return new Aplicacao(
        Optional.of(id),
        a.getCliente(),
        a.getConta(),
        a.getProduto(),
        a.getTipoAtivo(),
        a.getRentabilidade(),
        a.getCarenciaAte(),
        a.getDataAplicacao(),
        a.getPrincipal(),
        a.getFator(),
        a.getApuradoAte(),
        a.getCodigoNegociacao(),
        a.getQuantidade(),
        a.getPrecoMedio(),
        a.getSituacao(),
        a.getResgates());
  }

  @Dado("um cliente autenticado com conta ativa e saldo de {string}")
  public void preparar(String saldo) {
    when(seguranca.possuiAutorizacao(anyString())).thenReturn(true);
    conta =
        new ContaBancaria(
            Optional.of(idConta),
            "cliente1",
            DadosBancarios.cesbank("0001", "0001234567"),
            TipoConta.CACC,
            new Titular("João da Silva", "98765432100"),
            true,
            Dinheiro.reais(saldo),
            Dinheiro.reais("0.00"),
            LimitesTransferencia.maximos(), Optional.empty());
    when(contas.buscarPorIdentificador(idConta)).thenAnswer(i -> conta);
    when(lancamentos.incluir(any()))
        .thenAnswer(
            i -> {
              lancados.add(i.getArgument(0));
              return i.getArgument(0);
            });
    when(produtos.buscarPorIdentificador(any()))
        .thenAnswer(i -> Optional.ofNullable(catalogo.get(i.getArgument(0))).orElseThrow());
    when(produtos.existePorIdentificador(any()))
        .thenAnswer(i -> catalogo.containsKey(i.getArgument(0)));
    when(aplicacoes.incluir(any()))
        .thenAnswer(
            i -> {
              var id = new AplicacaoIdentificador("A" + (carteira.size() + 1));
              var salva = comIdentificador(i.getArgument(0), id);
              carteira.put(id, salva);
              return salva;
            });
    when(aplicacoes.buscarPorIdentificador(any()))
        .thenAnswer(i -> Optional.ofNullable(carteira.get(i.getArgument(0))).orElseThrow());
    when(aplicacoes.existePorIdentificador(any()))
        .thenAnswer(i -> carteira.containsKey(i.getArgument(0)));
    when(aplicacoes.existePorProduto(any()))
        .thenAnswer(
            i -> carteira.values().stream().anyMatch(a -> a.getProduto().equals(i.getArgument(0))));
    when(aplicacoes.existePosicaoAcao(any(), any()))
        .thenAnswer(i -> posicaoAcao(i.getArgument(0), i.getArgument(1)).isPresent());
    when(aplicacoes.identificarPosicaoAcao(any(), any()))
        .thenAnswer(i -> posicaoAcao(i.getArgument(0), i.getArgument(1)).orElseThrow());
    when(aplicacoes.identificarRendaFixaAtivas())
        .thenAnswer(
            i ->
                carteira.entrySet().stream()
                    .filter(
                        e ->
                            e.getValue().isRendaFixa()
                                && e.getValue().getSituacao() != SituacaoAplicacao.RESGATADA)
                    .map(Map.Entry::getKey)
                    .toList());
    when(cotacoes.cotacao(anyString()))
        .thenAnswer(i -> Optional.ofNullable(cotacoesVigentes.get(i.getArgument(0))).orElseThrow());
    IClienteOperacoesConsulta identidade = () -> "cliente1";
    servico =
        new AplicacaoServico(
            seguranca,
            aplicacoes,
            produtos,
            contas,
            lancamentos,
            Optional.of(identidade),
            Optional.of(indicadores),
            Optional.of(cotacoes));
    produtoServico = new ProdutoInvestimentoServico(seguranca, produtos, aplicacoes);
  }

  Optional<AplicacaoIdentificador> posicaoAcao(
      ContaBancariaIdentificador c, ProdutoInvestimentoIdentificador p) {
    return carteira.entrySet().stream()
        .filter(
            e ->
                !e.getValue().isRendaFixa()
                    && e.getValue().getConta().equals(c)
                    && e.getValue().getProduto().equals(p)
                    && e.getValue().getSituacao() != SituacaoAplicacao.RESGATADA)
        .map(Map.Entry::getKey)
        .findFirst();
  }

  @Dado("os indicadores CDI de {string} e IPCA de {string} ao ano")
  public void indicadores(String cdi, String ipca) {
    when(indicadores.cdiAnual(any())).thenReturn(new BigDecimal(cdi));
    when(indicadores.ipcaAnual(any())).thenReturn(new BigDecimal(ipca));
  }

  @Dado("a ação {string} cotada a {string} com corretagem de {string}")
  public void cotacao(String codigo, String valor, String corretagem) {
    cotacoesVigentes.put(codigo, Dinheiro.reais(valor));
    when(cotacoes.corretagem()).thenReturn(Dinheiro.reais(corretagem));
  }

  void cadastrar(
      TipoAtivo tipo,
      Optional<Rentabilidade> rentabilidade,
      Liquidez liquidez,
      int carencia,
      String minimo,
      Optional<String> codigo,
      boolean disponivel) {
    catalogo.put(
        idProduto,
        new ProdutoInvestimento(
            Optional.of(idProduto),
            "Produto de teste",
            tipo,
            rentabilidade,
            liquidez,
            carencia,
            Dinheiro.reais(minimo),
            codigo,
            disponivel));
  }

  void cdb(TipoRentabilidade tipo, String taxa, Liquidez liquidez, int carencia, String minimo) {
    cadastrar(
        TipoAtivo.CDB,
        Optional.of(new Rentabilidade(tipo, new BigDecimal(taxa))),
        liquidez,
        carencia,
        minimo,
        Optional.empty(),
        true);
  }

  @Dado("um CDB prefixado de {string} ao ano com liquidez diária e mínimo de {string}")
  public void prefixado(String taxa, String minimo) {
    cdb(TipoRentabilidade.PREFIXADO, taxa, Liquidez.DIARIA, 0, minimo);
  }

  @Dado("um CDB pós-fixado de {string} por cento do CDI com liquidez diária e mínimo de {string}")
  public void posFixado(String taxa, String minimo) {
    cdb(TipoRentabilidade.POS_FIXADO_CDI, taxa, Liquidez.DIARIA, 0, minimo);
  }

  @Dado("um CDB híbrido de IPCA mais {string} ao ano com liquidez diária e mínimo de {string}")
  public void hibrido(String taxa, String minimo) {
    cdb(TipoRentabilidade.HIBRIDO_IPCA, taxa, Liquidez.DIARIA, 0, minimo);
  }

  @Dado("um CDB prefixado de {string} ao ano com carência de {int} dias e mínimo de {string}")
  public void comCarencia(String taxa, int dias, String minimo) {
    cdb(TipoRentabilidade.PREFIXADO, taxa, Liquidez.CARENCIA, dias, minimo);
  }

  @Dado("uma ação {string} com mínimo de {string}")
  public void acao(String codigo, String minimo) {
    cadastrar(
        TipoAtivo.ACAO, Optional.empty(), Liquidez.DIARIA, 0, minimo, Optional.of(codigo), true);
  }

  @Dado("que o produto está indisponível")
  public void indisponivel() {
    var p = catalogo.get(idProduto);
    cadastrar(
        p.getTipoAtivo(),
        p.getRentabilidade(),
        p.getLiquidez(),
        p.getCarenciaDias(),
        p.getAplicacaoMinima().formatado(),
        p.getCodigoNegociacao(),
        false);
  }

  @Quando("o produto passa a render {string} ao ano")
  public void alterarProduto(String taxa) {
    prefixado(taxa, "100.00");
  }

  @Quando("aplico {string} no produto em {string}")
  public void aplicar(String valor, String data) {
    try {
      aplicacao =
          servico.aplicar(
              new PedidoAplicacao(
                  idProduto, idConta, Optional.of(Dinheiro.reais(valor)), Optional.empty()),
              em(data));
    } catch (RuntimeException e) {
      erro = e;
    }
  }

  @Dado("uma aplicação de {string} no produto em {string}")
  public void aplicacaoExistente(String valor, String data) {
    aplicar(valor, data);
    assertNull(erro);
  }

  @Quando("compro {int} ações em {string}")
  public void comprar(int quantidade, String data) {
    try {
      aplicacao =
          servico.aplicar(
              new PedidoAplicacao(
                  idProduto, idConta, Optional.empty(), Optional.of((long) quantidade)),
              em(data));
    } catch (RuntimeException e) {
      erro = e;
    }
  }

  @Dado("que comprei {int} ações em {string}")
  public void comprado(int quantidade, String data) {
    comprar(quantidade, data);
    assertNull(erro);
  }

  @Dado("que a ação {string} passa a valer {string}")
  public void novaCotacao(String codigo, String valor) {
    cotacoesVigentes.put(codigo, Dinheiro.reais(valor));
  }

  @Quando("o rendimento é apurado até {string}")
  public void apurar(String data) {
    servico.apurarRendimentos(LocalDate.parse(data));
  }

  @Quando("simulo o resgate total em {string}")
  public void simularTotal(String data) {
    try {
      simulacao =
          servico.simularResgate(
              aplicacao.getIdentificador().orElseThrow(), PedidoResgate.total(), em(data));
    } catch (RuntimeException e) {
      erro = e;
    }
  }

  void resgatar(PedidoResgate pedido, String data) {
    saldoAntesDoResgate = conta.getSaldo();
    try {
      simulacao = servico.resgatar(aplicacao.getIdentificador().orElseThrow(), pedido, em(data));
    } catch (RuntimeException e) {
      erro = e;
    }
  }

  @Quando("resgato {string} em {string}")
  public void resgatarValor(String valor, String data) {
    resgatar(new PedidoResgate(Optional.of(Dinheiro.reais(valor)), Optional.empty()), data);
  }

  @Quando("resgato o total em {string}")
  public void resgatarTotal(String data) {
    resgatar(PedidoResgate.total(), data);
  }

  @Quando("vendo {int} ações em {string}")
  public void vender(int quantidade, String data) {
    resgatar(new PedidoResgate(Optional.empty(), Optional.of((long) quantidade)), data);
  }

  @Quando("cadastro uma ação sem código de negociação")
  public void acaoSemCodigo() {
    try {
      cadastrar(
          TipoAtivo.ACAO, Optional.empty(), Liquidez.DIARIA, 0, "10.00", Optional.empty(), true);
    } catch (RuntimeException e) {
      erro = e;
    }
  }

  @Quando("o administrador exclui o produto")
  public void excluirProduto() {
    try {
      produtoServico.excluir(idProduto);
    } catch (RuntimeException e) {
      erro = e;
    }
  }

  Aplicacao atual() {
    return carteira.get(aplicacao.getIdentificador().orElseThrow());
  }

  @Então("a aplicação fica {string} com principal de {string}")
  public void situacaoPrincipal(String situacao, String principal) {
    assertNull(erro);
    assertEquals(SituacaoAplicacao.valueOf(situacao), atual().getSituacao());
    assertEquals(Dinheiro.reais(principal), atual().getPrincipal());
  }

  @Então("a conta fica com saldo de {string} e um lançamento de débito de {string}")
  public void contaDebitada(String saldo, String valor) {
    assertEquals(Dinheiro.reais(saldo), conta.getSaldo());
    assertEquals(1, lancados.size());
    assertEquals(NaturezaLancamento.DEBITO, lancados.getFirst().getNatureza());
    assertEquals(TipoLancamento.OUTROS, lancados.getFirst().getTipo());
    assertEquals(Dinheiro.reais(valor), lancados.getFirst().getValor());
    verify(contas).alterar(conta);
  }

  @Então("a operação é recusada com {string}")
  public void recusada(String trecho) {
    assertNotNull(erro);
    assertTrue(
        Objects.requireNonNull(erro.getMessage()).contains(trecho),
        () -> "Mensagem inesperada: " + erro.getMessage());
  }

  @Então("a conta não é alterada")
  public void contaInalterada() {
    verify(contas, never()).alterar(any());
    verify(lancamentos, never()).incluir(any());
    verify(aplicacoes, never()).incluir(any());
    assertEquals(Dinheiro.reais("10000.00"), conta.getSaldo());
  }

  @Então("o saldo da aplicação é {string}")
  public void saldo(String valor) {
    assertEquals(Dinheiro.reais(valor), atual().getSaldo());
  }

  @Então("a simulação não tem erro")
  public void semErro() {
    assertNull(erro);
    assertNotNull(simulacao);
  }

  @Então(
      "a alíquota de IR é {string} com {int} dias, {string} com {int}, {string} com {int},"
          + " {string} com {int}, {string} com {int} e {string} com {int}")
  public void aliquotasIr(
      String a1, int d1, String a2, int d2, String a3, int d3, String a4, int d4, String a5, int d5,
      String a6, int d6) {
    var esperado = Map.of(d1, a1, d2, a2, d3, a3, d4, a4, d5, a5, d6, a6);
    esperado.forEach(
        (dias, aliquota) ->
            assertEquals(
                0, new BigDecimal(aliquota).compareTo(TabelaRegressiva.aliquotaIr(dias)), "dias " + dias));
  }

  @Então(
      "a alíquota de IOF é {string} com {int} dia, {string} com {int}, {string} com {int},"
          + " {string} com {int} e {string} com {int}")
  public void aliquotasIof(
      String a1, int d1, String a2, int d2, String a3, int d3, String a4, int d4, String a5, int d5) {
    var esperado = Map.of(d1, a1, d2, a2, d3, a3, d4, a4, d5, a5);
    esperado.forEach(
        (dias, aliquota) ->
            assertEquals(
                0,
                new BigDecimal(aliquota).compareTo(TabelaRegressiva.aliquotaIof(dias)),
                "dias " + dias));
  }

  @Então("a simulação mostra bruto {string}, IR {string}, IOF {string} e líquido {string}")
  public void conferirSimulacao(String bruto, String ir, String iof, String liquido) {
    assertNull(erro);
    assertEquals(Dinheiro.reais(bruto), simulacao.valorBruto());
    assertEquals(Dinheiro.reais(ir), simulacao.impostoRenda());
    assertEquals(Dinheiro.reais(iof), simulacao.iof());
    assertEquals(Dinheiro.reais(liquido), simulacao.valorLiquido());
    verify(aplicacoes, never()).alterar(any());
  }

  @Então("a aplicação fica {string} com saldo de {string}")
  public void situacaoSaldo(String situacao, String saldo) {
    assertNull(erro);
    assertEquals(SituacaoAplicacao.valueOf(situacao), atual().getSituacao());
    assertEquals(Dinheiro.reais(saldo), atual().getSaldo());
    assertEquals(1, atual().getResgates().size());
  }

  @Então("a data da aplicação continua {string}")
  public void dataOriginal(String data) {
    assertEquals(LocalDate.parse(data), atual().getDataAplicacao());
  }

  @Então("a conta recebe o valor líquido do resgate")
  public void contaCreditada() {
    assertEquals(saldoAntesDoResgate.somar(simulacao.valorLiquido()), conta.getSaldo());
    assertEquals(NaturezaLancamento.CREDITO, lancados.getLast().getNatureza());
    assertEquals(simulacao.valorLiquido(), lancados.getLast().getValor());
  }

  @Então("a posição tem {int} ações com preço médio de {string}")
  public void posicao(int quantidade, String precoMedio) {
    assertNull(erro);
    assertEquals(1, carteira.size());
    assertEquals(quantidade, atual().getQuantidade());
    assertEquals(Dinheiro.reais(precoMedio), atual().getPrecoMedio());
  }

  @Então("a venda credita {string} com resultado de {string}")
  public void venda(String liquido, String resultado) {
    assertNull(erro);
    assertEquals(Dinheiro.reais(liquido), simulacao.valorLiquido());
    assertEquals(0, new BigDecimal(resultado).compareTo(simulacao.resultado()));
    assertEquals(saldoAntesDoResgate.somar(Dinheiro.reais(liquido)), conta.getSaldo());
  }

  @Então("a posição fica {string} com {int} ações")
  public void posicaoSituacao(String situacao, int quantidade) {
    assertEquals(SituacaoAplicacao.valueOf(situacao), atual().getSituacao());
    assertEquals(quantidade, atual().getQuantidade());
  }

  @Então("o cadastro do produto é recusado")
  public void cadastroRecusado() {
    assertInstanceOf(IllegalArgumentException.class, erro);
  }

  @Então("a exclusão é recusada")
  public void exclusaoRecusada() {
    assertInstanceOf(IllegalStateException.class, erro);
    verify(produtos, never()).excluir(any());
  }
}
