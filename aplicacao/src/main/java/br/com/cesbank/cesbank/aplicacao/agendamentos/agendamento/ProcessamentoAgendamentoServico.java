package br.com.cesbank.cesbank.aplicacao.agendamentos.agendamento;

import br.com.cesbank.cesbank.aplicacao.agendamentos.agendamento.spi.*;
import br.com.cesbank.cesbank.dominio.agendamentos.agendamento.spi.*;
import br.com.cesbank.cesbank.dominio.agendamentos.ocorrenciaexecucao.*;
import br.com.cesbank.cesbank.dominio.agendamentos.ocorrenciaexecucao.spi.*;
import java.time.*;
import java.util.*;

/**
 * Processa uma ocorrência em uma transação. Avisos usam transação posterior à tentativa financeira.
 */
public final class ProcessamentoAgendamentoServico {
  /** Sinaliza ao executor que a transação financeira precisa terminar antes do novo registro. */
  public static final class FalhaPagamentoExcecao extends IllegalStateException {
    public FalhaPagamentoExcecao(RuntimeException causa) {
      super("Tentativa financeira exige rollback", causa);
    }
  }

  private final IAgendamentoRepositorio series;
  private final IOcorrenciaExecucaoRepositorio ocorrencias;
  private final Optional<IExecucaoPagamento> pagamentos;
  private final IAvisoAgendamento avisos;
  private final PoliticaTentativas politica;

  public ProcessamentoAgendamentoServico(
      IAgendamentoRepositorio series,
      IOcorrenciaExecucaoRepositorio ocorrencias,
      IExecucaoPagamento pagamentos,
      IAvisoAgendamento avisos,
      PoliticaTentativas politica) {
    this(series, ocorrencias, Optional.of(Objects.requireNonNull(pagamentos)), avisos, politica);
  }

  public ProcessamentoAgendamentoServico(
      IAgendamentoRepositorio series,
      IOcorrenciaExecucaoRepositorio ocorrencias,
      Optional<IExecucaoPagamento> pagamentos,
      IAvisoAgendamento avisos,
      PoliticaTentativas politica) {
    this.series = Objects.requireNonNull(series);
    this.ocorrencias = Objects.requireNonNull(ocorrencias);
    this.pagamentos = Objects.requireNonNull(pagamentos);
    this.avisos = Objects.requireNonNull(avisos);
    this.politica = Objects.requireNonNull(politica);
  }

  public void processar(OcorrenciaExecucaoIdentificador id, Instant instante) {
    Objects.requireNonNull(id);
    Objects.requireNonNull(instante);

    var previa = ocorrencias.buscarPorIdentificador(id);
    series.bloquear(previa.getAgendamento());
    ocorrencias.bloquear(id);
    var serie = series.buscarPorIdentificador(previa.getAgendamento());
    var o = ocorrencias.buscarPorIdentificador(id);

    if (o.avisoPendente()) {
      if (instante.isBefore(o.getProximaTentativa())) return;
      String motivo =
          o.getTentativas().isEmpty()
              ? "Prazo de execução esgotado"
              : o.getTentativas().getLast().motivo();
      try {
        avisos.notificarFalha(serie.getCliente(), "aviso:" + o.getReferencia(), motivo);
      } catch (RuntimeException erro) {
        o.adiarAviso(instante.plusSeconds(60));
        ocorrencias.alterar(o);
        return;
      }
      // O adaptador local pode ter confirmado junto com a gravação durável do aviso.
      o = ocorrencias.buscarPorIdentificador(id);
      if (o.avisoPendente()) {
        o.confirmarAviso();
        ocorrencias.alterar(o);
      }
      return;
    }

    if (!o.devida(instante) || pagamentos.isEmpty()) return;
    if (instante.atZone(OcorrenciaExecucao.FUSO).toLocalDate().isAfter(o.getExecucao()))
      o.expirar(instante);
    else {
      ResultadoExecucao resultado;
      try {
        resultado =
            pagamentos
                .orElseThrow()
                .executar(
                    serie.getCliente(),
                    serie.getConta(),
                    o.getPagamento(),
                    o.getReferencia(),
                    instante);
      } catch (RuntimeException erro) {
        throw new FalhaPagamentoExcecao(erro);
      }
      o.registrar(resultado, instante, politica);
    }

    ocorrencias.alterar(o);
  }

  /** Chamar somente em nova transação, após rollback da tentativa financeira. */
  public void registrarFalhaTecnica(OcorrenciaExecucaoIdentificador id, Instant instante) {
    Objects.requireNonNull(id);
    Objects.requireNonNull(instante);

    var previa = ocorrencias.buscarPorIdentificador(id);
    series.bloquear(previa.getAgendamento());
    ocorrencias.bloquear(id);
    var o = ocorrencias.buscarPorIdentificador(id);

    if (!o.devida(instante)) return;
    if (instante.atZone(OcorrenciaExecucao.FUSO).toLocalDate().isAfter(o.getExecucao()))
      o.expirar(instante);
    else
      o.registrar(
          new ResultadoExecucao("TEMPORARIO", "Operação indisponível", Optional.empty()),
          instante,
          politica);

    ocorrencias.alterar(o);
  }
}
