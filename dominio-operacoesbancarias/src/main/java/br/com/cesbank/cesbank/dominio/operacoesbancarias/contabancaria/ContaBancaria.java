package br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria;

import dev.sauloaraujo.d5.framework.dominio.IAgregado;
import java.util.*;
import org.apache.commons.lang3.Validate;

public final class ContaBancaria implements IAgregado<ContaBancariaIdentificador> {
  public static final int TAMANHO_REFERENCIA_ABERTURA = 64;
  public static final String AGENCIA_PADRAO = "0001";
  private final Optional<ContaBancariaIdentificador> identificador;
  private final String cliente;
  private final SubtipoConta subtipo;
  private final List<TitularConta> titulares;
  private Optional<
          br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.spi
              .IAutorizacaoDebitoConjunto>
      autorizador = Optional.empty();
  private final DadosBancarios dadosBancarios;
  private final TipoConta tipoConta;
  private final Titular titular;
  private final boolean ativa;
  private Dinheiro saldo;
  private final Dinheiro bloqueado;
  private LimitesTransferencia limites;
  private final Optional<String> referenciaAbertura;

  public ContaBancaria(
      Optional<ContaBancariaIdentificador> identificador,
      String cliente,
      DadosBancarios dadosBancarios,
      TipoConta tipoConta,
      Titular titular,
      boolean ativa,
      Dinheiro saldo,
      Dinheiro bloqueado,
      LimitesTransferencia limites,
      Optional<String> referenciaAbertura) {
    this(
        identificador,
        cliente,
        dadosBancarios,
        tipoConta,
        titular,
        ativa,
        saldo,
        bloqueado,
        limites,
        referenciaAbertura,
        SubtipoConta.INDIVIDUAL,
        List.of(new TitularConta(cliente, titular)));
  }

  public ContaBancaria(
      Optional<ContaBancariaIdentificador> identificador,
      String cliente,
      DadosBancarios dadosBancarios,
      TipoConta tipoConta,
      Titular titular,
      boolean ativa,
      Dinheiro saldo,
      Dinheiro bloqueado,
      LimitesTransferencia limites,
      Optional<String> referenciaAbertura,
      SubtipoConta subtipo,
      List<TitularConta> titulares) {
    this.subtipo = Objects.requireNonNull(subtipo);
    this.titulares = List.copyOf(titulares);
    Validate.isTrue(!titulares.isEmpty(), "Titulares obrigatórios");
    Validate.isTrue(
        titulares.getFirst().equals(new TitularConta(cliente, titular)),
        "Solicitante deve ser o primeiro titular");
    Validate.isTrue(
        titulares.stream().map(TitularConta::cliente).distinct().count() == titulares.size(),
        "Titular repetido");
    Validate.isTrue(
        titulares.stream().map(t -> t.titular().documento()).distinct().count() == titulares.size(),
        "Documento de titular repetido");
    Validate.isTrue(
        subtipo == SubtipoConta.INDIVIDUAL ? titulares.size() == 1 : titulares.size() >= 2,
        "Quantidade de titulares incompatível com o subtipo");
    this.identificador = Objects.requireNonNull(identificador);
    this.referenciaAbertura = Objects.requireNonNull(referenciaAbertura);
    referenciaAbertura.ifPresent(r ->
        Validate.isTrue(
            !r.isBlank() && r.length() <= TAMANHO_REFERENCIA_ABERTURA,
            "Referência de abertura inválida"));
    this.cliente = Validate.notBlank(cliente, "Cliente obrigatório");
    this.dadosBancarios = Objects.requireNonNull(dadosBancarios);
    this.tipoConta = Objects.requireNonNull(tipoConta);
    this.titular = Objects.requireNonNull(titular);
    this.ativa = ativa;
    this.saldo = Objects.requireNonNull(saldo);
    this.bloqueado = Objects.requireNonNull(bloqueado);
    this.limites = Objects.requireNonNull(limites);
    Validate.isTrue(
        saldo.moeda().equals(bloqueado.moeda()) && saldo.moeda().equals(limites.diario().moeda()),
        "Saldo, bloqueio e limites devem estar na mesma moeda");
  }

  public Dinheiro getSaldoDisponivel() {
    return bloqueado.maiorQue(saldo) ? Dinheiro.zero(saldo.moeda()) : saldo.subtrair(bloqueado);
  }

  public Optional<RecusaMovimentacao> avaliarDebito(
      Dinheiro valor, Dinheiro transferidoNoDia, boolean noturno) {
    return avaliarDebito(valor, transferidoNoDia, noturno, limites);
  }

  public Optional<RecusaMovimentacao> avaliarDebito(
      Dinheiro valor, Dinheiro transferidoNoDia, boolean noturno, LimitesTransferencia vigentes) {
    Objects.requireNonNull(valor);
    Objects.requireNonNull(transferidoNoDia);
    Objects.requireNonNull(vigentes);
    Validate.isTrue(valor.isPositivo(), "O valor do débito deve ser maior que zero");
    Validate.validState(ativa, "Conta de origem inativa");
    return vigentes
        .avaliar(valor, transferidoNoDia, noturno)
        .or(() ->
            valor.maiorQue(getSaldoDisponivel())
                ? Optional.of(RecusaMovimentacao.SALDO_INSUFICIENTE)
                : Optional.empty());
  }

  public boolean pertenceAo(String cliente) {
    Objects.requireNonNull(cliente);
    return titulares.stream().anyMatch(t -> t.cliente().equals(cliente));
  }

  public SubtipoConta getSubtipo() {
    return subtipo;
  }

  public List<TitularConta> getTitulares() {
    return titulares;
  }

  public Set<String> clientesTitulares() {
    return titulares.stream()
        .map(TitularConta::cliente)
        .collect(java.util.stream.Collectors.toUnmodifiableSet());
  }

  public void vincularAutorizador(
      br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.spi.IAutorizacaoDebitoConjunto
          fonte) {
    Validate.validState(autorizador.isEmpty(), "Autorizador já vinculado");
    autorizador = Optional.of(Objects.requireNonNull(fonte));
  }

  public ContaBancaria comBloqueado(Dinheiro novoBloqueio) {
    var copia =
        new ContaBancaria(
            identificador,
            cliente,
            dadosBancarios,
            tipoConta,
            titular,
            ativa,
            saldo,
            novoBloqueio,
            limites,
            referenciaAbertura,
            subtipo,
            titulares);
    autorizador.ifPresent(copia::vincularAutorizador);
    return copia;
  }

  public void debitar(Dinheiro valor) {
    Validate.validState(
        subtipo != SubtipoConta.CONJUNTA_SIMPLES,
        "Débito conjunto exige uma referência e aprovação de todos os titulares");
    debitar(valor, "individual-ou-solidaria");
  }

  public void debitar(Dinheiro valor, String referencia) {
    Objects.requireNonNull(valor);
    Validate.isTrue(valor.isPositivo(), "O valor do débito deve ser maior que zero");
    Validate.validState(ativa, "Conta de origem inativa");
    Validate.validState(
        !valor.maiorQue(getSaldoDisponivel()), RecusaMovimentacao.SALDO_INSUFICIENTE.mensagem());
    Validate.notBlank(referencia, "Referência de débito obrigatória");
    if (subtipo == SubtipoConta.CONJUNTA_SIMPLES) {
      autorizador
          .orElseThrow(() -> new IllegalStateException("Aprovação conjunta indisponível"))
          .autorizar(this, referencia, valor);
    }
    saldo = saldo.subtrair(valor);
  }

  public void creditar(Dinheiro valor) {
    Objects.requireNonNull(valor);
    Validate.isTrue(valor.isPositivo(), "O valor do crédito deve ser maior que zero");
    Validate.validState(ativa, RecusaMovimentacao.CONTA_INEXISTENTE_OU_INATIVA.mensagem());
    saldo = saldo.somar(valor);
  }

  public void configurarLimites(LimitesTransferencia limites) {
    Objects.requireNonNull(limites);
    Validate.isTrue(
        limites.diario().moeda().equals(saldo.moeda()), "Limites devem estar na moeda da conta");
    this.limites = limites;
  }

  @Override
  public Optional<ContaBancariaIdentificador> getIdentificador() {
    return identificador;
  }

  public String getCliente() {
    return cliente;
  }

  public DadosBancarios getDadosBancarios() {
    return dadosBancarios;
  }

  public TipoConta getTipoConta() {
    return tipoConta;
  }

  public Titular getTitular() {
    return titular;
  }

  public boolean isAtiva() {
    return ativa;
  }

  public Dinheiro getSaldo() {
    return saldo;
  }

  public Dinheiro getBloqueado() {
    return bloqueado;
  }

  public LimitesTransferencia getLimites() {
    return limites;
  }

  public Optional<String> getReferenciaAbertura() {
    return referenciaAbertura;
  }

  public static ContaBancaria abrir(
      String referencia,
      String cliente,
      DadosBancarios dadosBancarios,
      TipoConta tipoConta,
      Titular titular,
      LimitesTransferencia limites) {
    Validate.notBlank(referencia, "Referência de abertura obrigatória");
    return new ContaBancaria(
        Optional.empty(),
        cliente,
        dadosBancarios,
        tipoConta,
        titular,
        true,
        Dinheiro.zero(Dinheiro.REAL),
        Dinheiro.zero(Dinheiro.REAL),
        limites,
        Optional.of(referencia));
  }
}
