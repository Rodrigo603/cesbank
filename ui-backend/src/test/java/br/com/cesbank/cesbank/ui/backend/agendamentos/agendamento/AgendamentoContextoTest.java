package br.com.cesbank.cesbank.ui.backend.agendamentos.agendamento;

import static org.junit.jupiter.api.Assertions.*;

import br.com.cesbank.cesbank.dominio.agendamentos.agendamento.spi.IAgendamentoRepositorio;
import br.com.cesbank.cesbank.dominio.agendamentos.ocorrenciaexecucao.spi.IOcorrenciaExecucaoRepositorio;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(
    properties = {
      "spring.datasource.url=jdbc:h2:mem:f004-contexto;DB_CLOSE_DELAY=-1",
      "spring.datasource.username=sa",
      "spring.datasource.password=",
      "spring.jpa.hibernate.ddl-auto=create-drop",
      "cesbank.agendamentos.ativo=false"
    })
class AgendamentoContextoTest {
  @Autowired IAgendamentoRepositorio series;
  @Autowired IOcorrenciaExecucaoRepositorio ocorrencias;
  @Autowired AgendamentoControlador controlador;
  @Autowired br.com.cesbank.cesbank.dominio.agendamentos.agendamento.AgendamentoServico dominio;
  @Autowired ExecutorAgendamentos executor;
  @Autowired org.springframework.scheduling.config.ScheduledTaskRegistrar agendadorAgendamentos;

  @Test
  void registraComponentesD5SemInventarIntegracoesExternas() {
    assertNotNull(series);
    assertNotNull(ocorrencias);
    assertNotNull(controlador);
    assertTrue(agendadorAgendamentos.getScheduledTasks().isEmpty());
    assertThrows(IllegalStateException.class, () -> dominio.clienteAutenticado());
  }
}
