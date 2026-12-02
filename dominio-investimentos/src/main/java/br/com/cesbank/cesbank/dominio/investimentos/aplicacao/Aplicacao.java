package br.com.cesbank.cesbank.dominio.investimentos.aplicacao;

import br.com.cesbank.cesbank.dominio.investimentos.produtoinvestimento.*;
import br.com.cesbank.cesbank.dominio.investimentos.produtoinvestimento.spi.IIndicadoresConsulta;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.*;
import dev.sauloaraujo.d5.framework.dominio.IAgregado;
import java.math.*;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;
import org.apache.commons.lang3.Validate;

public final class Aplicacao implements IAgregado<AplicacaoIdentificador> {
  public static final int CASAS_FATOR = 16;
  public static final String SALDO_INSUFICIENTE_PARA_RESGATE =
      "SaldoInsuficienteParaResgate: O valor solicitado no resgate é maior que o saldo aplicado.";
  public static final String CARENCIA_NAO_CUMPRIDA =
      "CarenciaNaoCumprida: O resgate foi solicitado antes do fim do período de carência do produto.";
  private static final MathContext PRECISAO = Rentabilidade.PRECISAO;
  private static final BigDecimal CEM = BigDecimal.valueOf(100);
  private final Optional<AplicacaoIdentificador> identificador;
  private final String cliente;
  private final ContaBancariaIdentificador conta;
  private final ProdutoInvestimentoIdentificador produto;
  private final TipoAtivo tipoAtivo;
  private final Optional<Rentabilidade> rentabilidade;
  private final Optional<LocalDate> carenciaAte;
  private final LocalDate dataAplicacao;
  private Dinheiro principal;
  private BigDecimal fator;
  private LocalDate apuradoAte;
  private final Optional<String> codigoNegociacao;
  private long quantidade;
  private Dinheiro precoMedio;
  private SituacaoAplicacao situacao;
  private final List<RegistroResgate> resgates;

  public Aplicacao(
      Optional<AplicacaoIdentificador> identificador,
      String cliente,
      ContaBancariaIdentificador conta,
      ProdutoInvestimentoIdentificador produto,
      TipoAtivo tipoAtivo,
      Optional<Rentabilidade> rentabilidade,
      Optional<LocalDate> carenciaAte,
      LocalDate dataAplicacao,
      Dinheiro principal,
      BigDecimal fator,
      LocalDate apuradoAte,
      Optional<String> codigoNegociacao,
      long quantidade,
      Dinheiro precoMedio,
      SituacaoAplicacao situacao,
      List<RegistroResgate> resgates) {
    this.identificador = Objects.requireNonNull(identificador);
    this.cliente = Validate.notBlank(cliente, "Cliente obrigatório");
    this.conta = Objects.requireNonNull(conta);
    this.produto = Objects.requireNonNull(produto);
    this.tipoAtivo = Objects.requireNonNull(tipoAtivo);
    this.rentabilidade = Objects.requireNonNull(rentabilidade);
    this.carenciaAte = Objects.requireNonNull(carenciaAte);
    this.dataAplicacao = Objects.requireNonNull(dataAplicacao);
    this.principal = Objects.requireNonNull(principal);
    this.apuradoAte = Objects.requireNonNull(apuradoAte);
    this.codigoNegociacao = Objects.requireNonNull(codigoNegociacao);
    this.precoMedio = Objects.requireNonNull(precoMedio);
    this.situacao = Objects.requireNonNull(situacao);
    this.resgates = new ArrayList<>(Objects.requireNonNull(resgates));
    Objects.requireNonNull(fator);
    Validate.isTrue(fator.compareTo(BigDecimal.ONE) >= 0, "Fator acumulado inválido");
    this.fator = fator.setScale(CASAS_FATOR, RoundingMode.HALF_EVEN);
    this.quantidade = quantidade;
    Validate.isTrue(quantidade >= 0, "Quantidade negativa");
    Validate.isTrue(!apuradoAte.isBefore(dataAplicacao), "Apuração anterior à aplicação");
    if (tipoAtivo.isRendaFixa()) {
      Validate.isTrue(rentabilidade.isPresent(), "Renda fixa exige rentabilidade");
      Validate.isTrue(codigoNegociacao.isEmpty() && quantidade == 0, "Renda fixa sem quantidade");
    } else {
      Validate.isTrue(rentabilidade.isEmpty() && carenciaAte.isEmpty(), "Ação sem rentabilidade");
      Validate.isTrue(codigoNegociacao.isPresent(), "Ação exige código de negociação");
    }
  }

  public static Aplicacao rendaFixa(
      String cliente,
      ContaBancariaIdentificador conta,
      ProdutoInvestimento produto,
      Dinheiro valor,
      LocalDate data) {
    Objects.requireNonNull(produto);
    Objects.requireNonNull(valor);
    Validate.isTrue(produto.isRendaFixa(), "Produto não é de renda fixa");
    return new Aplicacao(
        Optional.empty(),
        cliente,
        conta,
        produto.getIdentificador().orElseThrow(),
        produto.getTipoAtivo(),
        produto.getRentabilidade(),
        produto.carenciaAte(data),
        data,
        valor,
        BigDecimal.ONE,
        data,
        Optional.empty(),
        0,
        Dinheiro.zero(valor.moeda()),
        SituacaoAplicacao.ATIVA,
        List.of());
  }

  public static Aplicacao acao(
      String cliente,
      ContaBancariaIdentificador conta,
      ProdutoInvestimento produto,
      long quantidade,
      Dinheiro cotacao,
      Dinheiro corretagem,
      LocalDate data) {
    Objects.requireNonNull(produto);
    Validate.isTrue(!produto.isRendaFixa(), "Produto não é ação");
    var aplicacao =
        new Aplicacao(
            Optional.empty(),
            cliente,
            conta,
            produto.getIdentificador().orElseThrow(),
            produto.getTipoAtivo(),
            Optional.empty(),
            Optional.empty(),
            data,
            Dinheiro.zero(cotacao.moeda()),
            BigDecimal.ONE,
            data,
            produto.getCodigoNegociacao(),
            0,
            Dinheiro.zero(cotacao.moeda()),
            SituacaoAplicacao.ATIVA,
            List.of());
    aplicacao.comprar(quantidade, cotacao, corretagem);
    return aplicacao;
  }

  public static Dinheiro custoCompra(long quantidade, Dinheiro cotacao, Dinheiro corretagem) {
    Validate.isTrue(quantidade > 0, "A quantidade deve ser maior que zero");
    return multiplicar(cotacao, quantidade).somar(Objects.requireNonNull(corretagem));
  }

  private static Dinheiro multiplicar(Dinheiro valor, long quantidade) {
    return new Dinheiro(valor.valor().multiply(BigDecimal.valueOf(quantidade)), valor.moeda());
  }

  private static Dinheiro centavos(BigDecimal valor, String moeda) {
    return new Dinheiro(valor.setScale(Dinheiro.CASAS_DECIMAIS, RoundingMode.HALF_EVEN), moeda);
  }

  public boolean isRendaFixa() {
    return tipoAtivo.isRendaFixa();
  }

  public void apurar(LocalDate ate, IIndicadoresConsulta indicadores) {
    Objects.requireNonNull(ate);
    Objects.requireNonNull(indicadores);
    Validate.validState(isRendaFixa(), "Somente renda fixa tem rendimento apurado");
    if (situacao == SituacaoAplicacao.RESGATADA || !ate.isAfter(apuradoAte)) return;
    var taxa = rentabilidade.orElseThrow();
    for (var dia = apuradoAte.plusDays(1); !dia.isAfter(ate); dia = dia.plusDays(1))
      fator =
          fator
              .multiply(taxa.fatorDiario(dia, indicadores), PRECISAO)
              .setScale(CASAS_FATOR, RoundingMode.HALF_EVEN);
    apuradoAte = ate;
  }

  public Dinheiro getSaldo() {
    return isRendaFixa()
        ? centavos(principal.valor().multiply(fator), principal.moeda())
        : multiplicar(precoMedio, quantidade);
  }

  public Dinheiro getValorAplicado() {
    return isRendaFixa() ? principal : multiplicar(precoMedio, quantidade);
  }

  public void comprar(long quantidade, Dinheiro cotacao, Dinheiro corretagem) {
    var custo = custoCompra(quantidade, cotacao, corretagem);
    Validate.validState(!isRendaFixa(), "Somente ações são compradas por quantidade");
    Validate.validState(situacao != SituacaoAplicacao.RESGATADA, "Posição encerrada");
    var total = multiplicar(precoMedio, this.quantidade).somar(custo);
    this.quantidade += quantidade;
    precoMedio =
        new Dinheiro(
            total
                .valor()
                .divide(
                    BigDecimal.valueOf(this.quantidade),
                    Dinheiro.CASAS_DECIMAIS,
                    RoundingMode.HALF_EVEN),
            total.moeda());
  }

  public SimulacaoResgate simularResgate(
      PedidoResgate pedido,
      LocalDate data,
      Optional<Dinheiro> cotacao,
      Optional<Dinheiro> corretagem) {
    Objects.requireNonNull(pedido);
    Objects.requireNonNull(data);
    Objects.requireNonNull(cotacao);
    Objects.requireNonNull(corretagem);
    Validate.isTrue(!data.isBefore(dataAplicacao), "Resgate anterior à aplicação");
    Validate.validState(situacao != SituacaoAplicacao.RESGATADA, "Aplicação já resgatada");
    return isRendaFixa()
        ? simularRendaFixa(pedido, data)
        : simularVenda(pedido, data, cotacao.orElseThrow(), corretagem.orElseThrow());
  }

  private SimulacaoResgate simularRendaFixa(PedidoResgate pedido, LocalDate data) {
    Validate.isTrue(pedido.quantidade().isEmpty(), "Renda fixa é resgatada por valor");
    Validate.validState(apuradoAte.equals(data), "Rendimento não apurado até a data do resgate");
    carenciaAte.ifPresent(c -> Validate.validState(!data.isBefore(c), CARENCIA_NAO_CUMPRIDA));
    var saldo = getSaldo();
    var bruto = pedido.valor().orElse(saldo);
    Validate.isTrue(!bruto.maiorQue(saldo), SALDO_INSUFICIENTE_PARA_RESGATE);
    var moeda = saldo.moeda();
    var rendimentoTotal = saldo.valor().subtract(principal.valor());
    var rendimento =
        bruto.equals(saldo)
            ? rendimentoTotal
            : rendimentoTotal
                .multiply(bruto.valor())
                .divide(saldo.valor(), Dinheiro.CASAS_DECIMAIS, RoundingMode.HALF_EVEN);
    var dias = ChronoUnit.DAYS.between(dataAplicacao, data);
    var aliquotaIof = TabelaRegressiva.aliquotaIof(dias);
    var aliquotaIr = TabelaRegressiva.aliquotaIr(dias);
    var iof = centavos(rendimento.multiply(aliquotaIof).divide(CEM, PRECISAO), moeda);
    var ir =
        centavos(
            rendimento.subtract(iof.valor()).multiply(aliquotaIr).divide(CEM, PRECISAO), moeda);
    return new SimulacaoResgate(
        data,
        bruto,
        bruto.subtrair(centavos(rendimento, moeda)),
        rendimento.setScale(Dinheiro.CASAS_DECIMAIS),
        ir,
        iof,
        Dinheiro.zero(moeda),
        bruto.subtrair(ir).subtrair(iof),
        dias,
        aliquotaIr,
        aliquotaIof,
        0);
  }

  private SimulacaoResgate simularVenda(
      PedidoResgate pedido, LocalDate data, Dinheiro cotacao, Dinheiro corretagem) {
    Validate.isTrue(pedido.valor().isEmpty(), "Ações são vendidas por quantidade");
    long vendida = pedido.quantidade().orElse(quantidade);
    Validate.isTrue(vendida > 0 && vendida <= quantidade, SALDO_INSUFICIENTE_PARA_RESGATE);
    var bruto = multiplicar(cotacao, vendida);
    Validate.isTrue(bruto.maiorQue(corretagem), "O valor da venda não cobre a corretagem");
    var liquido = bruto.subtrair(corretagem);
    var custo = multiplicar(precoMedio, vendida);
    var moeda = bruto.moeda();
    return new SimulacaoResgate(
        data,
        bruto,
        custo,
        liquido.valor().subtract(custo.valor()),
        Dinheiro.zero(moeda),
        Dinheiro.zero(moeda),
        corretagem,
        liquido,
        ChronoUnit.DAYS.between(dataAplicacao, data),
        BigDecimal.ZERO,
        BigDecimal.ZERO,
        vendida);
  }

  public void resgatar(SimulacaoResgate simulacao) {
    Objects.requireNonNull(simulacao);
    Validate.validState(situacao != SituacaoAplicacao.RESGATADA, "Aplicação já resgatada");
    if (isRendaFixa()) {
      Validate.isTrue(simulacao.data().equals(apuradoAte), "Simulação desatualizada");
      Validate.isTrue(!simulacao.principal().maiorQue(principal), SALDO_INSUFICIENTE_PARA_RESGATE);
      principal = principal.subtrair(simulacao.principal());
      situacao =
          principal.isPositivo()
              ? SituacaoAplicacao.RESGATADA_PARCIALMENTE
              : SituacaoAplicacao.RESGATADA;
    } else {
      Validate.isTrue(simulacao.quantidade() <= quantidade, SALDO_INSUFICIENTE_PARA_RESGATE);
      quantidade -= simulacao.quantidade();
      situacao =
          quantidade > 0 ? SituacaoAplicacao.RESGATADA_PARCIALMENTE : SituacaoAplicacao.RESGATADA;
    }
    resgates.add(RegistroResgate.de(simulacao));
  }

  @Override
  public Optional<AplicacaoIdentificador> getIdentificador() {
    return identificador;
  }

  public String getCliente() {
    return cliente;
  }

  public ContaBancariaIdentificador getConta() {
    return conta;
  }

  public ProdutoInvestimentoIdentificador getProduto() {
    return produto;
  }

  public TipoAtivo getTipoAtivo() {
    return tipoAtivo;
  }

  public Optional<Rentabilidade> getRentabilidade() {
    return rentabilidade;
  }

  public Optional<LocalDate> getCarenciaAte() {
    return carenciaAte;
  }

  public LocalDate getDataAplicacao() {
    return dataAplicacao;
  }

  public Dinheiro getPrincipal() {
    return principal;
  }

  public BigDecimal getFator() {
    return fator;
  }

  public LocalDate getApuradoAte() {
    return apuradoAte;
  }

  public Optional<String> getCodigoNegociacao() {
    return codigoNegociacao;
  }

  public long getQuantidade() {
    return quantidade;
  }

  public Dinheiro getPrecoMedio() {
    return precoMedio;
  }

  public SituacaoAplicacao getSituacao() {
    return situacao;
  }

  public List<RegistroResgate> getResgates() {
    return List.copyOf(resgates);
  }
}
