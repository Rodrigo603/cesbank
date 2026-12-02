package br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix;

import dev.sauloaraujo.d5.framework.dominio.IAgregado;
import java.time.Instant;
import java.util.*;
import org.apache.commons.lang3.Validate;

public final class RequisicaoChavePix implements IAgregado<RequisicaoChavePixIdentificador> {
  private final RequisicaoChavePixIdentificador identificador;
  private final String cliente;
  private final String conta;
  private final TipoOperacaoChavePix operacao;
  private final String assinaturaPedido;
  private final MotivoOperacaoChavePix motivo;
  private final Instant solicitadaEm;
  private SituacaoRequisicaoChavePix situacao;
  private Optional<String> vinculo;
  private Optional<String> resultado;

  public RequisicaoChavePix(
      RequisicaoChavePixIdentificador identificador,
      String assinaturaPedido,
      String cliente,
      String conta,
      TipoOperacaoChavePix operacao,
      MotivoOperacaoChavePix motivo,
      Instant solicitadaEm,
      SituacaoRequisicaoChavePix situacao,
      Optional<String> vinculo,
      Optional<String> resultado) {
    this.identificador = Objects.requireNonNull(identificador);
    this.assinaturaPedido = Validate.notBlank(assinaturaPedido, "Assinatura do pedido obrigatória");
    Validate.matchesPattern(assinaturaPedido, "[0-9a-f]{64}", "Assinatura do pedido inválida");
    this.cliente = Validate.notBlank(cliente, "Cliente obrigatório");
    this.conta = Validate.notBlank(conta, "Conta obrigatória");
    this.operacao = Objects.requireNonNull(operacao);
    this.motivo = Objects.requireNonNull(motivo);
    this.solicitadaEm = Objects.requireNonNull(solicitadaEm);
    this.situacao = Objects.requireNonNull(situacao);
    this.vinculo = Objects.requireNonNull(vinculo);
    this.resultado = Objects.requireNonNull(resultado);
    Validate.isTrue(
        (situacao == SituacaoRequisicaoChavePix.EM_PROCESSAMENTO) == resultado.isEmpty(),
        "Resultado incompatível com a situação da requisição");
  }

  public void concluir(String vinculo, String resultado) {
    this.vinculo = Optional.of(Validate.notBlank(vinculo, "Vínculo obrigatório"));
    finalizar(resultado, SituacaoRequisicaoChavePix.CONCLUIDA);
  }

  public void recusar(String resultado) {
    this.vinculo = Optional.empty();
    finalizar(resultado, SituacaoRequisicaoChavePix.RECUSADA);
  }

  private void finalizar(String resultado, SituacaoRequisicaoChavePix situacao) {
    Validate.validState(
        this.situacao == SituacaoRequisicaoChavePix.EM_PROCESSAMENTO,
        "Requisição já finalizada");
    this.resultado = Optional.of(Validate.notBlank(resultado, "Resultado obrigatório"));
    this.situacao = situacao;
  }

  public ResultadoRequisicaoChavePix resultado() {
    return new ResultadoRequisicaoChavePix(situacao, vinculo, resultado);
  }

  public boolean mesmoPedido(String assinatura) {
    return assinaturaPedido.equals(Objects.requireNonNull(assinatura));
  }

  @Override
  public Optional<RequisicaoChavePixIdentificador> getIdentificador() {
    return Optional.of(identificador);
  }

  public String getCliente() { return cliente; }
  public String getAssinaturaPedido() { return assinaturaPedido; }
  public String getConta() { return conta; }
  public TipoOperacaoChavePix getOperacao() { return operacao; }
  public MotivoOperacaoChavePix getMotivo() { return motivo; }
  public Instant getSolicitadaEm() { return solicitadaEm; }
  public SituacaoRequisicaoChavePix getSituacao() { return situacao; }
  public Optional<String> getVinculo() { return vinculo; }
  public Optional<String> getResultado() { return resultado; }
}
