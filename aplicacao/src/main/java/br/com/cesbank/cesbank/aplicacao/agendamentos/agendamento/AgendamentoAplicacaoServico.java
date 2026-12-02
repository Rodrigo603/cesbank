package br.com.cesbank.cesbank.aplicacao.agendamentos.agendamento;

import br.com.cesbank.cesbank.aplicacao.agendamentos.agendamento.spi.IAgendamentoAplicacaoRepositorio;
import br.com.cesbank.cesbank.dominio.agendamentos.agendamento.*;
import br.com.cesbank.cesbank.dominio.agendamentos.ocorrenciaexecucao.OcorrenciaExecucaoIdentificador;
import dev.sauloaraujo.d5.framework.aplicacao.IConsultaResultado;
import dev.sauloaraujo.d5.framework.aplicacao.impl.AgregadoAplicacaoServicoAbstrato;
import java.util.List;
import java.util.Objects;

/** CQRS: aplicação consulta projeções; comandos pertencem ao serviço de domínio. */
public final class AgendamentoAplicacaoServico
    extends AgregadoAplicacaoServicoAbstrato<
        AgendamentoIdentificador,
        Agendamento,
        AgendamentoAutorizacoes,
        AgendamentoProjecao,
        AgendamentoConsulta> {
  private final AgendamentoServico dominio;
  private final IAgendamentoAplicacaoRepositorio consultas;

  public AgendamentoAplicacaoServico(
      IAgendamentoAplicacaoRepositorio repositorio, AgendamentoServico dominio) {
    super(repositorio, dominio);
    this.dominio = Objects.requireNonNull(dominio);
    this.consultas = Objects.requireNonNull(repositorio);
  }

  @Override
  public IConsultaResultado<AgendamentoProjecao> pesquisar(AgendamentoConsulta consulta) {
    Objects.requireNonNull(consulta);
    return super.pesquisar(consulta.paraCliente(dominio.clienteAutenticado()));
  }

  public List<AgendamentoProjecao.Ocorrencia> historico(AgendamentoIdentificador serie) {
    dominio.buscar(serie);
    return consultas.ocorrenciasDaSerie(serie);
  }

  public AgendamentoProjecao.Ocorrencia ocorrencia(
      AgendamentoIdentificador serie, OcorrenciaExecucaoIdentificador id) {
    dominio.buscar(serie);
    return consultas.buscarOcorrencia(serie, id);
  }
}
