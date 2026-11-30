package br.com.cesbank.cesbank.dominio.credito.propostacredito;

import dev.sauloaraujo.d5.framework.dominio.IAgregado;
import java.math.*;
import java.time.*;
import java.util.*;
import org.apache.commons.lang3.Validate;

public final class PropostaCredito implements IAgregado<PropostaCreditoIdentificador> {
  private final Optional<PropostaCreditoIdentificador> identificador;
  private final String cliente;
  private CondicoesEmprestimo condicoes;
  private final PoliticaCredito politica;
  private final Instant expiraEm;
  private String situacao;
  private Optional<DecisaoCredito> decisao;
  private Optional<String> contrato;

  public PropostaCredito(
      Optional<PropostaCreditoIdentificador> identificador,
      String cliente,
      CondicoesEmprestimo condicoes,
      PoliticaCredito politica,
      Instant expiraEm,
      String situacao,
      Optional<DecisaoCredito> decisao,
      Optional<String> contrato) {
    this.identificador = Objects.requireNonNull(identificador);
    this.cliente = Validate.notBlank(cliente, "Cliente obrigatório");
    this.condicoes = Objects.requireNonNull(condicoes);
    this.politica = Objects.requireNonNull(politica);
    this.expiraEm = Objects.requireNonNull(expiraEm);
    this.situacao = Objects.requireNonNull(situacao);
    this.decisao = Objects.requireNonNull(decisao);
    this.contrato = Objects.requireNonNull(contrato);
    politica.validar(
        condicoes.valor(),
        condicoes.meses(),
        condicoes.contratacao(),
        condicoes.primeiroVencimento());
    CustoEfetivoTotal.calcular(condicoes);
    Validate.isTrue(
        Set.of("SIMULADA", "APROVADA", "RECUSADA", "CONTRATADA").contains(situacao),
        "Situação inválida");
    Validate.isTrue((situacao.equals("SIMULADA")) == decisao.isEmpty(), "Decisão inconsistente");
    decisao.ifPresent(
        d ->
            Validate.isTrue(
                d.resultado().equals("RECUSADO") == situacao.equals("RECUSADA"),
                "Decisão incompatível"));
    Validate.isTrue(
        situacao.equals("CONTRATADA") == contrato.isPresent(), "Contrato inconsistente");
    contrato.ifPresent(s -> Validate.notBlank(s, "Contrato vazio"));
  }

  public void analisar(
      BigDecimal rendaMensal,
      BigDecimal parcelasAtivas,
      BigDecimal mediaMovimentacao,
      boolean restricao,
      Instant instante) {
    Objects.requireNonNull(instante);
    for (var v : List.of(rendaMensal, parcelasAtivas, mediaMovimentacao))
      Validate.isTrue(v.signum() >= 0, "Dado de análise negativo");
    validarValidade(instante);
    Validate.validState(situacao.equals("SIMULADA"), "Proposta já analisada");
    var margem = rendaMensal.multiply(politica.comprometimentoMaximo()).subtract(parcelasAtivas);
    String resultado = "APROVADO", motivo = "Critérios de crédito atendidos";
    if (restricao || mediaMovimentacao.signum() == 0) {
      resultado = "RECUSADO";
      motivo = restricao ? "Restrição cadastral" : "Histórico de movimentação insuficiente";
    } else if (margem.signum() <= 0) {
      resultado = "RECUSADO";
      motivo = "Comprometimento de renda excedido";
    } else if (CalculoPrice.prestacao(
                condicoes.valor(), condicoes.jurosMensais(), condicoes.meses())
            .compareTo(margem)
        > 0) {
      var nova =
          condicoes
              .valor()
              .multiply(margem)
              .divide(
                  CalculoPrice.prestacao(
                      condicoes.valor(), condicoes.jurosMensais(), condicoes.meses()),
                  2,
                  RoundingMode.DOWN);
      while (nova.compareTo(politica.valorMinimo()) >= 0
          && CalculoPrice.prestacao(nova, condicoes.jurosMensais(), condicoes.meses())
                  .compareTo(margem)
              > 0) nova = nova.subtract(new BigDecimal("0.01"));
      if (nova.compareTo(politica.valorMinimo()) < 0
          || nova.compareTo(
                  condicoes.tarifa().add(TributoCredito.calcular(condicoes.comValor(nova))))
              <= 0) {
        resultado = "RECUSADO";
        motivo = "Comprometimento de renda excedido";
      } else {
        condicoes = condicoes.comValor(nova);
        resultado = "REDUZIDO";
        motivo = "Valor reduzido para respeitar comprometimento de renda";
      }
    }
    decisao = Optional.of(new DecisaoCredito(resultado, motivo, instante));
    situacao = resultado.equals("RECUSADO") ? "RECUSADA" : "APROVADA";
  }

  private void validarValidade(Instant instante) {
    Validate.validState(Objects.requireNonNull(instante).isBefore(expiraEm), "PropostaExpirada");
  }

  public void validarContratacao(Instant instante) {
    validarValidade(instante);
    Validate.validState(situacao.equals("APROVADA"), "Simulação e aprovação prévias obrigatórias");
  }

  public void validarElegibilidade(
      BigDecimal renda, BigDecimal parcelasAtivas, BigDecimal movimentacao, boolean restricao) {
    for (var v : List.of(renda, parcelasAtivas, movimentacao))
      Validate.isTrue(v.signum() >= 0, "Dado de crédito negativo");
    Validate.validState(
        !restricao && movimentacao.signum() > 0,
        "Elegibilidade de crédito mudou; faça nova análise");
    Validate.validState(
        parcelasAtivas
                .add(
                    CalculoPrice.prestacao(
                        condicoes.valor(), condicoes.jurosMensais(), condicoes.meses()))
                .compareTo(renda.multiply(politica.comprometimentoMaximo()))
            <= 0,
        "ComprometimentoDeRendaExcedido");
  }

  public void validarConta(boolean titular, boolean mesmaInstituicao, boolean ativa) {
    Validate.isTrue(
        titular && mesmaInstituicao && ativa,
        "Conta deve ser ativa, do próprio cliente e da mesma instituição");
  }

  public void vincularContrato(String identificador, Instant instante) {
    Validate.notBlank(identificador, "Contrato obrigatório");
    validarContratacao(instante);
    contrato = Optional.of(identificador);
    situacao = "CONTRATADA";
  }

  @Override
  public Optional<PropostaCreditoIdentificador> getIdentificador() {
    return identificador;
  }

  public String getCliente() {
    return cliente;
  }

  public CondicoesEmprestimo getCondicoes() {
    return condicoes;
  }

  public PoliticaCredito getPolitica() {
    return politica;
  }

  public Instant getExpiraEm() {
    return expiraEm;
  }

  public String getSituacao() {
    return situacao;
  }

  public Optional<DecisaoCredito> getDecisao() {
    return decisao;
  }

  public Optional<String> getContrato() {
    return contrato;
  }
}
