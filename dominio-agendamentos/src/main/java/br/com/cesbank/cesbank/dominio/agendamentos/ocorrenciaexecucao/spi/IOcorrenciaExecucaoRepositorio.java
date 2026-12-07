package br.com.cesbank.cesbank.dominio.agendamentos.ocorrenciaexecucao.spi;

import br.com.cesbank.cesbank.dominio.agendamentos.agendamento.AgendamentoIdentificador;
import br.com.cesbank.cesbank.dominio.agendamentos.ocorrenciaexecucao.*;
import dev.sauloaraujo.d5.framework.dominio.spi.IAgregadoRepositorio;
import java.time.Instant;
import java.util.List;

public interface IOcorrenciaExecucaoRepositorio
    extends IAgregadoRepositorio<OcorrenciaExecucaoIdentificador, OcorrenciaExecucao> {
  void bloquear(OcorrenciaExecucaoIdentificador identificador);

  OcorrenciaExecucao buscarPorReferencia(String referencia);

  List<OcorrenciaExecucaoIdentificador> daSerie(AgendamentoIdentificador serie);

  List<OcorrenciaExecucaoIdentificador> trabalhos(Instant instante, int limite);

  List<OcorrenciaExecucaoIdentificador> avisosPendentes(Instant instante, int limite);
}
