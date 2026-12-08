package br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria;

import dev.sauloaraujo.d5.framework.dominio.IAgregado;
import java.util.*;
import org.apache.commons.lang3.Validate;

public final class ContaBancaria implements IAgregado<ContaBancariaIdentificador> {
  public static final int TAMANHO_REFERENCIA_ABERTURA = 64;
  public static final String AGENCIA_PADRAO = "0001";
  private final Optional<ContaBancariaIdentificador> identificador;
  private final String cliente;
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
    this.identificador = Objects.requireNonNull(identificador);
    this.referenciaAbertura = Objects.requireNonNull(referenciaAbertura);
    referenciaAbertura.ifPresent(
        r ->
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
        saldo.moeda().equals(bloqueado.moeda())
            && saldo.moeda().equals(limites.diario().moeda()),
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
        .or(
            () ->
                valor.maiorQue(getSaldoDisponivel())
                    ? Optional.of(RecusaMovimentacao.SALDO_INSUFICIENTE)
                    : Optional.empty());
  }

  public void debitar(Dinheiro valor) {
    Objects.requireNonNull(valor);
    Validate.isTrue(valor.isPositivo(), "O valor do débito deve ser maior que zero");
    Validate.validState(ativa, "Conta de origem inativa");
    Validate.validState(
        !valor.maiorQue(getSaldoDisponivel()), RecusaMovimentacao.SALDO_INSUFICIENTE.mensagem());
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
