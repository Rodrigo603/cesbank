package br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.*;
import dev.sauloaraujo.d5.framework.dominio.IAgregado;
import java.time.Instant;
import java.util.*;
import org.apache.commons.lang3.Validate;

public final class Transferencia implements IAgregado<IdentificadorPontaAPonta> {
  private final IdentificadorPontaAPonta identificador;
  private final IdRequisicao idRequisicao;
  private final String cliente;
  private final ContaBancariaIdentificador contaOrigem;
  private final ContaBancariaIdentificador contaDestino;
  private final DestinoTransferencia destino;
  private final Dinheiro valor;
  private final Instant criadaEm;
  private SituacaoTransacao situacao;
  private Optional<RecusaMovimentacao> recusa;
  private Optional<MotivoDevolucao> motivoDevolucao;
  private Optional<Comprovante> comprovante;
  private final List<RegistroSituacao> historico;

  public Transferencia(
      IdentificadorPontaAPonta identificador,
      IdRequisicao idRequisicao,
      String cliente,
      ContaBancariaIdentificador contaOrigem,
      ContaBancariaIdentificador contaDestino,
      DestinoTransferencia destino,
      Dinheiro valor,
      Instant criadaEm,
      SituacaoTransacao situacao,
      Optional<RecusaMovimentacao> recusa,
      Optional<MotivoDevolucao> motivoDevolucao,
      Optional<Comprovante> comprovante,
      List<RegistroSituacao> historico) {
    this.identificador = Objects.requireNonNull(identificador);
    this.idRequisicao = Objects.requireNonNull(idRequisicao);
    this.cliente = Validate.notBlank(cliente, "Cliente obrigatório");
    this.contaOrigem = Objects.requireNonNull(contaOrigem);
    this.contaDestino = Objects.requireNonNull(contaDestino);
    this.destino = Objects.requireNonNull(destino);
    this.valor = Objects.requireNonNull(valor);
    this.criadaEm = Objects.requireNonNull(criadaEm);
    this.situacao = Objects.requireNonNull(situacao);
    this.recusa = Objects.requireNonNull(recusa);
    this.motivoDevolucao = Objects.requireNonNull(motivoDevolucao);
    this.comprovante = Objects.requireNonNull(comprovante);
    this.historico = new ArrayList<>(Objects.requireNonNull(historico));
    Validate.isTrue(!contaOrigem.equals(contaDestino), TransferenciaServico.MESMA_CONTA);
    Validate.isTrue(valor.isPositivo(), "O valor da transferência deve ser maior que zero");
    Validate.isTrue(
        !this.historico.isEmpty()
            && this.historico.getFirst().situacao() == SituacaoTransacao.EM_PROCESSAMENTO
            && this.historico.getLast().situacao() == situacao,
        "Histórico de situações inconsistente");
    Validate.isTrue(
        recusa.isPresent() == (situacao == SituacaoTransacao.REJEITADA),
        "Somente transferência rejeitada tem código de rejeição");
    Validate.isTrue(
        motivoDevolucao.isPresent() == (situacao == SituacaoTransacao.DEVOLVIDA),
        "Somente transferência devolvida tem motivo de devolução");
    Validate.isTrue(
        comprovante.isPresent()
            == (situacao == SituacaoTransacao.EFETIVADA || situacao == SituacaoTransacao.DEVOLVIDA),
        "Somente transferência concluída com sucesso tem comprovante");
  }

  public static Transferencia iniciar(
      IdentificadorPontaAPonta identificador,
      IdRequisicao idRequisicao,
      String cliente,
      ContaBancariaIdentificador contaOrigem,
      ContaBancariaIdentificador contaDestino,
      DestinoTransferencia destino,
      Dinheiro valor,
      Instant instante) {
    Objects.requireNonNull(instante);
    return new Transferencia(
        identificador,
        idRequisicao,
        cliente,
        contaOrigem,
        contaDestino,
        destino,
        valor,
        instante,
        SituacaoTransacao.EM_PROCESSAMENTO,
        Optional.empty(),
        Optional.empty(),
        Optional.empty(),
        List.of(new RegistroSituacao(SituacaoTransacao.EM_PROCESSAMENTO, instante)));
  }

  private void evoluir(SituacaoTransacao nova, Instant instante) {
    Validate.validState(
        situacao.podeEvoluirPara(nova), "Transição de %s para %s não prevista", situacao, nova);
    Validate.validState(
        !instante.isBefore(historico.getLast().instante()),
        "A mudança de situação não pode ser anterior à última registrada");
    situacao = nova;
    historico.add(new RegistroSituacao(nova, instante));
  }

  public void efetivar(Comprovante comprovante, Instant instante) {
    Objects.requireNonNull(comprovante);
    Objects.requireNonNull(instante);
    Validate.isTrue(
        comprovante.identificador().equals(identificador) && comprovante.valor().equals(valor),
        "O comprovante pertence a outra transferência");
    evoluir(SituacaoTransacao.EFETIVADA, instante);
    this.comprovante = Optional.of(comprovante);
  }

  public void rejeitar(RecusaMovimentacao recusa, Instant instante) {
    Objects.requireNonNull(recusa);
    Objects.requireNonNull(instante);
    evoluir(SituacaoTransacao.REJEITADA, instante);
    this.recusa = Optional.of(recusa);
  }

  public void devolver(MotivoDevolucao motivo, Instant instante) {
    Objects.requireNonNull(motivo);
    Objects.requireNonNull(instante);
    evoluir(SituacaoTransacao.DEVOLVIDA, instante);
    this.motivoDevolucao = Optional.of(motivo);
  }

  public boolean corresponde(String cliente, PedidoTransferencia pedido) {
    Objects.requireNonNull(cliente);
    Objects.requireNonNull(pedido);
    return this.cliente.equals(cliente)
        && idRequisicao.equals(pedido.idRequisicao())
        && contaOrigem.equals(pedido.contaOrigem())
        && destino.equals(pedido.destino())
        && valor.equals(pedido.valor());
  }

  @Override
  public Optional<IdentificadorPontaAPonta> getIdentificador() {
    return Optional.of(identificador);
  }

  public IdRequisicao getIdRequisicao() {
    return idRequisicao;
  }

  public String getCliente() {
    return cliente;
  }

  public ContaBancariaIdentificador getContaOrigem() {
    return contaOrigem;
  }

  public ContaBancariaIdentificador getContaDestino() {
    return contaDestino;
  }

  public DestinoTransferencia getDestino() {
    return destino;
  }

  public Dinheiro getValor() {
    return valor;
  }

  public Instant getCriadaEm() {
    return criadaEm;
  }

  public SituacaoTransacao getSituacao() {
    return situacao;
  }

  public Optional<RecusaMovimentacao> getRecusa() {
    return recusa;
  }

  public Optional<MotivoDevolucao> getMotivoDevolucao() {
    return motivoDevolucao;
  }

  public Optional<Comprovante> getComprovante() {
    return comprovante;
  }

  public List<RegistroSituacao> getHistorico() {
    return List.copyOf(historico);
  }
}
