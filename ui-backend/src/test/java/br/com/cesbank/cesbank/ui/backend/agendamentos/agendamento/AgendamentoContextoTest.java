package br.com.cesbank.cesbank.ui.backend.agendamentos.agendamento;

import static org.junit.jupiter.api.Assertions.*;

import br.com.cesbank.cesbank.aplicacao.agendamentos.agendamento.ProcessamentoAgendamentoServico;
import br.com.cesbank.cesbank.aplicacao.agendamentos.agendamento.spi.IAvisoAgendamento;
import br.com.cesbank.cesbank.dominio.agendamentos.agendamento.Agendamento;
import br.com.cesbank.cesbank.dominio.agendamentos.agendamento.AgendamentoServico;
import br.com.cesbank.cesbank.dominio.agendamentos.agendamento.Frequencia;
import br.com.cesbank.cesbank.dominio.agendamentos.agendamento.RegraRecorrencia;
import br.com.cesbank.cesbank.dominio.agendamentos.agendamento.spi.IAgendamentoRepositorio;
import br.com.cesbank.cesbank.dominio.agendamentos.ocorrenciaexecucao.DadosPagamento;
import br.com.cesbank.cesbank.dominio.agendamentos.ocorrenciaexecucao.OcorrenciaExecucao;
import br.com.cesbank.cesbank.dominio.agendamentos.ocorrenciaexecucao.PoliticaTentativas;
import br.com.cesbank.cesbank.dominio.agendamentos.ocorrenciaexecucao.SituacaoOcorrencia;
import br.com.cesbank.cesbank.dominio.agendamentos.ocorrenciaexecucao.TipoPagamento;
import br.com.cesbank.cesbank.dominio.agendamentos.ocorrenciaexecucao.spi.IOcorrenciaExecucaoRepositorio;
import dev.sauloaraujo.d5.framework.dominio.spi.NaoAutenticadoExcecao;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest(
    properties = {
      "spring.datasource.url=${cesbank.test.datasource.url:jdbc:h2:mem:f004-contexto;DB_CLOSE_DELAY=-1}",
      "spring.datasource.username=${cesbank.test.datasource.username:sa}",
      "spring.datasource.password=${cesbank.test.datasource.password:}",
      "spring.jpa.hibernate.ddl-auto=create-drop",
      "cesbank.agendamentos.ativo=false"
    })
class AgendamentoContextoTest {
  @Autowired PlatformTransactionManager transacoes;
  @Autowired JdbcTemplate jdbc;
  @Autowired IAvisoAgendamento avisos;
  @Autowired IAgendamentoRepositorio series;
  @Autowired IOcorrenciaExecucaoRepositorio ocorrencias;
  @Autowired AgendamentoControlador controlador;
  @Autowired AgendamentoServico dominio;
  @Autowired ExecutorAgendamentos executor;
  @Autowired ScheduledTaskRegistrar agendadorAgendamentos;

  @Test
  void registraComponentesD5SemInventarIntegracoesExternas() {
    assertNotNull(series);
    assertNotNull(ocorrencias);
    assertNotNull(controlador);
    assertTrue(agendadorAgendamentos.getScheduledTasks().isEmpty());
    assertThrows(NaoAutenticadoExcecao.class, () -> dominio.clienteAutenticado());
  }

  @Test
  @WithMockUser(username = "u", authorities = "USUARIO")
  void identidadeIntegradaUsaClienteDaSessao() {
    assertEquals("u", dominio.clienteAutenticado());
  }

  private OcorrenciaExecucao criarFalha() {
    var dia = LocalDate.of(2026, 12, 1);
    var serie =
        series.incluir(
            new Agendamento(
                Optional.empty(),
                "u",
                "1",
                UUID.randomUUID().toString(),
                "aviso-integrado",
                new RegraRecorrencia(
                    dia, Frequencia.AVULSA, Optional.empty(), Optional.empty(), false),
                false));
    return ocorrencias.incluir(
        new OcorrenciaExecucao(
            Optional.empty(),
            serie.getIdentificador().orElseThrow(),
            1,
            UUID.randomUUID().toString(),
            dia,
            dia,
            new DadosPagamento(TipoPagamento.PIX, "destino", new BigDecimal("10.00")),
            SituacaoOcorrencia.FALHADA,
            List.of(),
            Instant.parse("2026-12-01T03:00:00Z"),
            Optional.empty(),
            false));
  }

  @Test
  void avisoInternoPersisteUmaVezMesmoSemProvedorFinanceiro() {
    long antes = jdbc.queryForObject("select count(*) from NCL_NOTIFICACAO_CLIENTE", Long.class);

    new TransactionTemplate(transacoes)
        .executeWithoutResult(
            t -> {
              var o = criarFalha();
              var servico =
                  new ProcessamentoAgendamentoServico(
                      series, ocorrencias, Optional.empty(), avisos, new PoliticaTentativas(3, 60));
              var agora = Instant.parse("2026-12-05T12:00:00Z");

              servico.processar(o.getIdentificador().orElseThrow(), agora);
              servico.processar(o.getIdentificador().orElseThrow(), agora);

              assertTrue(
                  ocorrencias
                      .buscarPorIdentificador(o.getIdentificador().orElseThrow())
                      .isAvisoConfirmado());
            });

    assertEquals(
        antes + 1, jdbc.queryForObject("select count(*) from NCL_NOTIFICACAO_CLIENTE", Long.class));
  }

  @Test
  void rollbackReverteAvisoEConfirmacaoJuntos() {
    long antes = jdbc.queryForObject("select count(*) from NCL_NOTIFICACAO_CLIENTE", Long.class);

    assertThrows(
        IllegalStateException.class,
        () ->
            new TransactionTemplate(transacoes)
                .executeWithoutResult(
                    t -> {
                      var o = criarFalha();
                      avisos.notificarFalha("u", "aviso:" + o.getReferencia(), "Prazo esgotado");
                      throw new IllegalStateException("Provocar rollback");
                    }));

    assertEquals(
        antes, jdbc.queryForObject("select count(*) from NCL_NOTIFICACAO_CLIENTE", Long.class));
  }
}
