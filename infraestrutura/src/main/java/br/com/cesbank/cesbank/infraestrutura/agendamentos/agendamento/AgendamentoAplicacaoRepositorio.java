package br.com.cesbank.cesbank.infraestrutura.agendamentos.agendamento;

import br.com.cesbank.cesbank.aplicacao.agendamentos.agendamento.*;
import br.com.cesbank.cesbank.aplicacao.agendamentos.agendamento.spi.IAgendamentoAplicacaoRepositorio;
import br.com.cesbank.cesbank.dominio.agendamentos.agendamento.AgendamentoIdentificador;
import br.com.cesbank.cesbank.dominio.agendamentos.ocorrenciaexecucao.OcorrenciaExecucaoIdentificador;
import br.com.cesbank.cesbank.infraestrutura.agendamentos.ocorrenciaexecucao.IOcorrenciaExecucaoRepositorioJpa;
import dev.sauloaraujo.d5.framework.infraestrutura.AgregadoAplicacaoRepositorioAbstrato;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;
import org.springframework.data.domain.*;

public final class AgendamentoAplicacaoRepositorio
    extends AgregadoAplicacaoRepositorioAbstrato<
        AgendamentoProjecao, IAgendamentoAplicacaoRepositorio.Ordenacao, AgendamentoConsulta>
    implements IAgendamentoAplicacaoRepositorio {
  private final IAgendamentoRepositorioJpa jpa;
  private final IOcorrenciaExecucaoRepositorioJpa ocorrencias;

  public AgendamentoAplicacaoRepositorio(
      IAgendamentoRepositorioJpa jpa, IOcorrenciaExecucaoRepositorioJpa ocorrencias) {
    this.jpa = Objects.requireNonNull(jpa);
    this.ocorrencias = Objects.requireNonNull(ocorrencias);
  }

  @Override
  protected Page<AgendamentoProjecao> pesquisar(AgendamentoConsulta consulta, Pageable pageable) {
    return jpa.pesquisar(consulta.cliente(), pageable);
  }

  @Override
  protected String paraPropriedadeOrdenacao(Ordenacao ordenacao) {
    Objects.requireNonNull(ordenacao);
    return "identificador";
  }

  @Override
  public List<AgendamentoProjecao.Ocorrencia> ocorrenciasDaSerie(AgendamentoIdentificador serie) {
    Objects.requireNonNull(serie);
    return ocorrencias
        .findByAgendamentoIdentificadorOrderByNumero(Long.valueOf(serie.toString()))
        .stream()
        .map(o -> AgendamentoProjecao.Ocorrencia.de(o.paraDominio()))
        .toList();
  }

  @Override
  public AgendamentoProjecao.Ocorrencia buscarOcorrencia(
      AgendamentoIdentificador serie, OcorrenciaExecucaoIdentificador id) {
    Objects.requireNonNull(serie);
    Objects.requireNonNull(id);
    final Long identificador;
    try {
      identificador = Long.valueOf(id.toString());
    } catch (NumberFormatException erro) {
      throw new NoSuchElementException("Ocorrência inexistente");
    }
    var o =
        ocorrencias
            .findById(identificador)
            .orElseThrow(() -> new NoSuchElementException("Ocorrência inexistente"))
            .paraDominio();
    if (!o.getAgendamento().equals(serie))
      throw new NoSuchElementException("Ocorrência inexistente");
    return AgendamentoProjecao.Ocorrencia.de(o);
  }
}
