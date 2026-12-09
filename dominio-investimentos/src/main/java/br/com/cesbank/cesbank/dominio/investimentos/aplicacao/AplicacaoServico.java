package br.com.cesbank.cesbank.dominio.investimentos.aplicacao;

import br.com.cesbank.cesbank.dominio.Autorizacao;
import br.com.cesbank.cesbank.dominio.investimentos.aplicacao.spi.*;
import br.com.cesbank.cesbank.dominio.investimentos.produtoinvestimento.*;
import br.com.cesbank.cesbank.dominio.investimentos.produtoinvestimento.spi.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.spi.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.lancamentoconta.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.lancamentoconta.spi.ILancamentoContaRepositorio;
import dev.sauloaraujo.d5.framework.dominio.impl.AgregadoServicoAbstrato;
import dev.sauloaraujo.d5.framework.dominio.spi.ISegurancaServico;
import java.time.*;
import java.util.*;
import org.apache.commons.lang3.StringUtils;

public final class AplicacaoServico
    extends AgregadoServicoAbstrato<AplicacaoIdentificador, Aplicacao, AplicacaoAutorizacoes> {
  public static final String IDENTIFICADOR_INEXISTENTE_MODELO = "Aplicação inexistente: %s";
  public static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");
  public static final String CONTA_INEXISTENTE = "Conta inexistente";
  public static final String INDICADORES_PENDENTES =
      "Integração pendente: indicadores CDI e IPCA";
  public static final String COTACOES_PENDENTES = "Integração pendente: cotações de ações";

  private final IAplicacaoRepositorio aplicacoes;
  private final IProdutoInvestimentoRepositorio produtos;
  private final IContaBancariaRepositorio contas;
  private final ILancamentoContaRepositorio lancamentos;
  private final Optional<IClienteOperacoesConsulta> identidade;
  private final Optional<IIndicadoresConsulta> indicadores;
  private final Optional<ICotacaoConsulta> cotacoes;

  public AplicacaoServico(
      ISegurancaServico seguranca,
      IAplicacaoRepositorio aplicacoes,
      IProdutoInvestimentoRepositorio produtos,
      IContaBancariaRepositorio contas,
      ILancamentoContaRepositorio lancamentos,
      Optional<IClienteOperacoesConsulta> identidade,
      Optional<IIndicadoresConsulta> indicadores,
      Optional<ICotacaoConsulta> cotacoes) {
    super(seguranca, aplicacoes, "Aplicação existente: %s", IDENTIFICADOR_INEXISTENTE_MODELO);
    this.aplicacoes = Objects.requireNonNull(aplicacoes);
    this.produtos = Objects.requireNonNull(produtos);
    this.contas = Objects.requireNonNull(contas);
    this.lancamentos = Objects.requireNonNull(lancamentos);
    this.identidade = Objects.requireNonNull(identidade);
    this.indicadores = Objects.requireNonNull(indicadores);
    this.cotacoes = Objects.requireNonNull(cotacoes);
  }

  public String clienteAutenticado() {
    return IClienteOperacoesConsulta.exigir(identidade);
  }

  private IIndicadoresConsulta indicadores() {
    return indicadores.orElseThrow(() -> new IllegalStateException(INDICADORES_PENDENTES));
  }

  private ICotacaoConsulta cotacoes() {
    return cotacoes.orElseThrow(() -> new IllegalStateException(COTACOES_PENDENTES));
  }

  public static LocalDate dataDe(Instant instante) {
    return Objects.requireNonNull(instante).atZone(FUSO).toLocalDate();
  }

  @Override
  public AplicacaoAutorizacoes criarAutorizacoes(Optional<AplicacaoIdentificador> id) {
    Objects.requireNonNull(id);
    boolean permitido =
        getSegurancaServico().possuiAutorizacao(Autorizacao.USUARIO.name())
            || getSegurancaServico().possuiAutorizacao(Autorizacao.ADMINISTRADOR.name());
    if (permitido && id.isPresent()) {
      var aplicacao = aplicacoes.buscarPorIdentificador(id.orElseThrow());
      if (!aplicacao.getCliente().equals(clienteAutenticado()))
        throw new NoSuchElementException("Aplicação inexistente");
    }
    return new AplicacaoAutorizacoes(permitido);
  }

  public Aplicacao aplicar(PedidoAplicacao pedido, Instant instante) {
    Objects.requireNonNull(pedido);
    Objects.requireNonNull(instante);
    validarAutorizacao(Optional.empty(), AplicacaoAutorizacoes::getAplicar);
    var cliente = clienteAutenticado();
    var produto = produtos.buscarPorIdentificador(pedido.produto());
    var data = dataDe(instante);
    var conta = contaPropria(pedido.conta(), cliente);
    if (produto.isRendaFixa()) {
      var valor =
          pedido
              .valor()
              .orElseThrow(() -> new IllegalArgumentException("Renda fixa exige o valor aplicado"));
      produto.validarAplicacao(valor);
      debitar(conta, valor, produto, instante);
      return aplicacoes.incluir(
          Aplicacao.rendaFixa(cliente, pedido.conta(), produto, valor, data));
    }
    var quantidade =
        pedido
            .quantidade()
            .orElseThrow(() -> new IllegalArgumentException("Ações exigem a quantidade"));
    var cotacao = cotacoes().cotacao(produto.getCodigoNegociacao().orElseThrow());
    var corretagem = cotacoes().corretagem();
    var custo = Aplicacao.custoCompra(quantidade, cotacao, corretagem);
    produto.validarAplicacao(custo);
    debitar(conta, custo, produto, instante);
    var produtoId = produto.getIdentificador().orElseThrow();
    if (aplicacoes.existePosicaoAcao(pedido.conta(), produtoId)) {
      var id = aplicacoes.identificarPosicaoAcao(pedido.conta(), produtoId);
      aplicacoes.bloquear(id);
      var posicao = aplicacoes.buscarPorIdentificador(id);
      posicao.comprar(quantidade, cotacao, corretagem);
      aplicacoes.alterar(posicao);
      return posicao;
    }
    return aplicacoes.incluir(
        Aplicacao.acao(cliente, pedido.conta(), produto, quantidade, cotacao, corretagem, data));
  }

  public Aplicacao consultar(AplicacaoIdentificador id, Instant instante) {
    Objects.requireNonNull(instante);
    var aplicacao = buscar(id);
    if (aplicacao.isRendaFixa()) aplicacao.apurar(dataDe(instante), indicadores());
    return aplicacao;
  }

  public Optional<Dinheiro> cotacaoAtual(Aplicacao aplicacao) {
    Objects.requireNonNull(aplicacao);
    return aplicacao.getCodigoNegociacao().map(this::cotacao);
  }

  public Dinheiro corretagem() {
    return cotacoes().corretagem();
  }

  public Dinheiro cotacao(String codigoNegociacao) {
    return cotacoes().cotacao(Objects.requireNonNull(codigoNegociacao));
  }

  public SimulacaoResgate simularResgate(
      AplicacaoIdentificador id, PedidoResgate pedido, Instant instante) {
    Objects.requireNonNull(pedido);
    validarAutorizacao(Optional.of(id), AplicacaoAutorizacoes::getSimularResgate);
    var aplicacao = consultar(id, instante);
    return simular(aplicacao, pedido, dataDe(instante));
  }

  public SimulacaoResgate resgatar(
      AplicacaoIdentificador id, PedidoResgate pedido, Instant instante) {
    Objects.requireNonNull(pedido);
    Objects.requireNonNull(instante);
    validarAutorizacao(Optional.of(id), AplicacaoAutorizacoes::getResgatar);
    aplicacoes.bloquear(id);
    var aplicacao = aplicacoes.buscarPorIdentificador(id);
    var data = dataDe(instante);
    if (aplicacao.isRendaFixa()) aplicacao.apurar(data, indicadores());
    var simulacao = simular(aplicacao, pedido, data);
    aplicacao.resgatar(simulacao);
    contas.bloquear(aplicacao.getConta());
    var conta = contas.buscarPorIdentificador(aplicacao.getConta());
    conta.creditar(simulacao.valorLiquido());
    contas.alterar(conta);
    var produto = produtos.buscarPorIdentificador(aplicacao.getProduto());
    lancamentos.incluir(
        lancamento(
            conta, NaturezaLancamento.CREDITO, simulacao.valorLiquido(), "Resgate de ", produto, instante));
    aplicacoes.alterar(aplicacao);
    return simulacao;
  }

  public void apurarRendimentos(LocalDate ate) {
    Objects.requireNonNull(ate);
    var fonte = indicadores();
    for (var id : aplicacoes.identificarRendaFixaAtivas()) {
      aplicacoes.bloquear(id);
      var aplicacao = aplicacoes.buscarPorIdentificador(id);
      aplicacao.apurar(ate, fonte);
      aplicacoes.alterar(aplicacao);
    }
  }

  private SimulacaoResgate simular(Aplicacao aplicacao, PedidoResgate pedido, LocalDate data) {
    if (aplicacao.isRendaFixa())
      return aplicacao.simularResgate(pedido, data, Optional.empty(), Optional.empty());
    return aplicacao.simularResgate(
        pedido, data, cotacaoAtual(aplicacao), Optional.of(cotacoes().corretagem()));
  }

  private ContaBancaria contaPropria(ContaBancariaIdentificador id, String cliente) {
    ContaBancaria conta;
    try {
      contas.bloquear(id);
      conta = contas.buscarPorIdentificador(id);
    } catch (NoSuchElementException erro) {
      throw new NoSuchElementException(CONTA_INEXISTENTE);
    }
    if (!conta.pertenceAo(cliente)) throw new NoSuchElementException(CONTA_INEXISTENTE);
    return conta;
  }

  private void debitar(
      ContaBancaria conta, Dinheiro valor, ProdutoInvestimento produto, Instant instante) {
    conta.debitar(valor,"Aplicação no produto "+produto.getIdentificador().orElseThrow()+" em "+instante);
    contas.alterar(conta);
    lancamentos.incluir(
        lancamento(conta, NaturezaLancamento.DEBITO, valor, "Aplicação em ", produto, instante));
  }

  private static LancamentoConta lancamento(
      ContaBancaria conta,
      NaturezaLancamento natureza,
      Dinheiro valor,
      String prefixo,
      ProdutoInvestimento produto,
      Instant instante) {
    return new LancamentoConta(
        Optional.empty(),
        conta.getIdentificador().orElseThrow(),
        natureza,
        TipoLancamento.OUTROS,
        valor,
        instante,
        "INV-" + produto.getIdentificador().orElseThrow() + "-" + instante.toEpochMilli(),
        StringUtils.abbreviate(prefixo + produto.getNome(), LancamentoConta.TAMANHO_DESCRICAO));
  }
}
