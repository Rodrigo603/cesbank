package br.com.cesbank.cesbank.aplicacao.agendamentos.agendamento.spi;

import br.com.cesbank.cesbank.aplicacao.agendamentos.agendamento.*;
import br.com.cesbank.cesbank.dominio.agendamentos.agendamento.AgendamentoIdentificador;
import br.com.cesbank.cesbank.dominio.agendamentos.ocorrenciaexecucao.OcorrenciaExecucaoIdentificador;
import dev.sauloaraujo.d5.framework.aplicacao.IOrdenacao;
import dev.sauloaraujo.d5.framework.aplicacao.spi.IAgregadoAplicacaoRepositorio;
import java.util.List;

public interface IAgendamentoAplicacaoRepositorio
    extends IAgregadoAplicacaoRepositorio<AgendamentoProjecao, AgendamentoConsulta> {
  List<AgendamentoProjecao.Ocorrencia> ocorrenciasDaSerie(AgendamentoIdentificador serie);

  AgendamentoProjecao.Ocorrencia buscarOcorrencia(
      AgendamentoIdentificador serie, OcorrenciaExecucaoIdentificador ocorrencia);

  enum Ordenacao implements IOrdenacao<AgendamentoProjecao> {
    IDENTIFICADOR
  }
}
