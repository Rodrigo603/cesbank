package br.com.cesbank.cesbank.dominio.agendamentos.ocorrenciaexecucao;

import br.com.cesbank.cesbank.dominio.agendamentos.agendamento.AgendamentoIdentificador;
import dev.sauloaraujo.d5.framework.dominio.IAgregado;
import java.time.*;
import java.util.*;
import org.apache.commons.lang3.Validate;

public final class OcorrenciaExecucao implements IAgregado<OcorrenciaExecucaoIdentificador> {
  public static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");
  private final Optional<OcorrenciaExecucaoIdentificador> identificador;
  private final AgendamentoIdentificador agendamento;
  private final int numero;
  private String referencia;
  private LocalDate nominal;
  private LocalDate execucao;
  private DadosPagamento pagamento;
  private SituacaoOcorrencia situacao;
  private List<TentativaExecucao> tentativas;
  private Instant proximaTentativa;
  private Optional<String> transacao;
  private boolean avisoConfirmado;

  public OcorrenciaExecucao(
      Optional<OcorrenciaExecucaoIdentificador> identificador,
      AgendamentoIdentificador agendamento,
      int numero,
      String referencia,
      LocalDate nominal,
      LocalDate execucao,
      DadosPagamento pagamento,
      SituacaoOcorrencia situacao,
      List<TentativaExecucao> tentativas,
      Instant proximaTentativa,
      Optional<String> transacao,
      boolean avisoConfirmado) {
    this.identificador = Objects.requireNonNull(identificador);
    this.agendamento = Objects.requireNonNull(agendamento);
    Validate.isTrue(numero > 0, "Número positivo");
    this.numero = numero;
    this.referencia = UUID.fromString(Objects.requireNonNull(referencia)).toString();
    this.nominal = Objects.requireNonNull(nominal);
    this.execucao = Objects.requireNonNull(execucao);
    this.pagamento = Objects.requireNonNull(pagamento);
    this.situacao = Objects.requireNonNull(situacao);
    this.tentativas = List.copyOf(tentativas);
    this.proximaTentativa = Objects.requireNonNull(proximaTentativa);
    this.transacao = Objects.requireNonNull(transacao);
    this.avisoConfirmado = avisoConfirmado;
    Validate.isTrue(
        (situacao == SituacaoOcorrencia.EXECUTADA) == transacao.isPresent(),
        "Resultado inconsistente");
    transacao.ifPresent(t -> Validate.notBlank(t, "Transação vazia"));
    Validate.isTrue(
        !avisoConfirmado || situacao == SituacaoOcorrencia.FALHADA, "Aviso somente de falha");
  }

  public static OcorrenciaExecucao nova(
      AgendamentoIdentificador serie,
      int numero,
      LocalDate nominal,
      LocalDate execucao,
      DadosPagamento pagamento) {
    return new OcorrenciaExecucao(
        Optional.empty(),
        serie,
        numero,
        UUID.randomUUID().toString(),
        nominal,
        execucao,
        pagamento,
        SituacaoOcorrencia.PENDENTE,
        List.of(),
        execucao.atStartOfDay(FUSO).toInstant(),
        Optional.empty(),
        false);
  }

  public boolean devida(Instant instante) {
    Objects.requireNonNull(instante);
    return situacao == SituacaoOcorrencia.PENDENTE && !instante.isBefore(proximaTentativa);
  }

  public void registrar(
      ResultadoExecucao resultado, Instant instante, PoliticaTentativas politica) {
    Objects.requireNonNull(resultado);
    Objects.requireNonNull(instante);
    Objects.requireNonNull(politica);
    Validate.validState(devida(instante), "Ocorrência não está devida");
    Validate.validState(
        instante.atZone(FUSO).toLocalDate().equals(execucao), "Execução fora da data");
    var novas = new ArrayList<>(tentativas);
    novas.add(new TentativaExecucao(instante, resultado.motivo()));
    tentativas = List.copyOf(novas);
    if (resultado.resultado().equals("CONFIRMADO")) {
      situacao = SituacaoOcorrencia.EXECUTADA;
      transacao = resultado.transacao();
      return;
    }
    proximaTentativa = instante.plusSeconds(politica.intervaloMinutos() * 60L);
    if (resultado.resultado().equals("DEFINITIVO")
        || tentativas.size() >= politica.maximo()
        || !proximaTentativa.atZone(FUSO).toLocalDate().equals(execucao)) {
      situacao = SituacaoOcorrencia.FALHADA;
      proximaTentativa = instante;
    }
  }

  public void expirar(Instant instante) {
    Objects.requireNonNull(instante);
    Validate.validState(
        situacao == SituacaoOcorrencia.PENDENTE
            && instante.atZone(FUSO).toLocalDate().isAfter(execucao),
        "Ocorrência não expirou");
    situacao = SituacaoOcorrencia.FALHADA;
    proximaTentativa = instante;
  }

  private void validarAlteravel() {
    Validate.validState(
        situacao != SituacaoOcorrencia.EXECUTADA, "Ocorrência executada é imutável");
  }

  public void alterar(
      DadosPagamento pagamento, LocalDate nominal, LocalDate ajustada, LocalDate hoje) {
    Objects.requireNonNull(pagamento);
    Objects.requireNonNull(nominal);
    Objects.requireNonNull(ajustada);
    Objects.requireNonNull(hoje);
    boolean mesmaData = nominal.equals(this.nominal) && ajustada.equals(execucao);
    Validate.isTrue(
        mesmaData || nominal.isAfter(hoje) && ajustada.isAfter(hoje),
        "Nova data deve ser futura; a data vigente pode ser mantida");
    validarAlteravel();
    if (situacao == SituacaoOcorrencia.PENDENTE && !tentativas.isEmpty())
      referencia = UUID.randomUUID().toString();
    this.pagamento = pagamento;
    this.nominal = nominal;
    execucao = ajustada;
    if (!mesmaData && situacao == SituacaoOcorrencia.PENDENTE)
      proximaTentativa = ajustada.atStartOfDay(FUSO).toInstant();
  }

  public void cancelar(LocalDate hoje) {
    Objects.requireNonNull(hoje);
    validarAlteravel();
    Validate.validState(execucao.isAfter(hoje), "Cancelamento permitido até a véspera");
    situacao = SituacaoOcorrencia.CANCELADA;
  }

  public boolean cancelavel(LocalDate hoje) {
    Objects.requireNonNull(hoje);
    return situacao != SituacaoOcorrencia.EXECUTADA
        && situacao != SituacaoOcorrencia.CANCELADA
        && execucao.isAfter(hoje);
  }

  public boolean avisoPendente() {
    return situacao == SituacaoOcorrencia.FALHADA && !avisoConfirmado;
  }

  public void adiarAviso(Instant instante) {
    Objects.requireNonNull(instante);
    Validate.validState(avisoPendente(), "Aviso não está pendente");
    proximaTentativa = instante;
  }

  public void confirmarAviso() {
    Validate.validState(avisoPendente(), "Aviso não está pendente");
    avisoConfirmado = true;
  }

  public Optional<OcorrenciaExecucaoIdentificador> getIdentificador() {
    return identificador;
  }

  public AgendamentoIdentificador getAgendamento() {
    return agendamento;
  }

  public int getNumero() {
    return numero;
  }

  public String getReferencia() {
    return referencia;
  }

  public LocalDate getNominal() {
    return nominal;
  }

  public LocalDate getExecucao() {
    return execucao;
  }

  public DadosPagamento getPagamento() {
    return pagamento;
  }

  public SituacaoOcorrencia getSituacao() {
    return situacao;
  }

  public List<TentativaExecucao> getTentativas() {
    return tentativas;
  }

  public Instant getProximaTentativa() {
    return proximaTentativa;
  }

  public Optional<String> getTransacao() {
    return transacao;
  }

  public boolean isAvisoConfirmado() {
    return avisoConfirmado;
  }
}
