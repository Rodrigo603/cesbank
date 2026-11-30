package br.com.cesbank.cesbank.aplicacao.agendamentos.agendamento;

import br.com.cesbank.cesbank.dominio.agendamentos.agendamento.*;
import br.com.cesbank.cesbank.dominio.agendamentos.ocorrenciaexecucao.*;
import dev.sauloaraujo.d5.framework.aplicacao.IProjecao;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public record AgendamentoProjecao(
    String identificador, String conta, String frequencia, LocalDate inicio, boolean encerrado)
    implements IProjecao<Agendamento> {
  public AgendamentoProjecao {
    Objects.requireNonNull(identificador);
    Objects.requireNonNull(conta);
    Objects.requireNonNull(frequencia);
    Objects.requireNonNull(inicio);
  }

  public AgendamentoProjecao(
      Long id, String conta, String frequencia, LocalDate inicio, boolean encerrado) {
    this(id.toString(), conta, frequencia, inicio, encerrado);
  }

  /** Valores de exibição do histórico da série, sem expor a entidade mutável. */
  public record Ocorrencia(
      String identificador,
      int numero,
      LocalDate nominal,
      LocalDate execucao,
      TipoPagamento tipo,
      String destino,
      String valor,
      SituacaoOcorrencia situacao,
      List<TentativaExecucao> tentativas,
      Optional<String> transacao,
      boolean avisoConfirmado) {
    public Ocorrencia {
      Objects.requireNonNull(identificador);
      Objects.requireNonNull(nominal);
      Objects.requireNonNull(execucao);
      Objects.requireNonNull(tipo);
      Objects.requireNonNull(destino);
      Objects.requireNonNull(valor);
      Objects.requireNonNull(situacao);
      tentativas = List.copyOf(tentativas);
      Objects.requireNonNull(transacao);
    }

    public static Ocorrencia de(OcorrenciaExecucao o) {
      Objects.requireNonNull(o);
      return new Ocorrencia(
          o.getIdentificador().orElseThrow().toString(),
          o.getNumero(),
          o.getNominal(),
          o.getExecucao(),
          o.getPagamento().tipo(),
          o.getPagamento().destino(),
          o.getPagamento().valor().toPlainString(),
          o.getSituacao(),
          o.getTentativas(),
          o.getTransacao(),
          o.isAvisoConfirmado());
    }
  }
}
