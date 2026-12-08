package br.com.cesbank.cesbank.ui.backend.agendamentos.agendamento;

import static org.junit.jupiter.api.Assertions.*;

import br.com.cesbank.cesbank.dominio.agendamentos.agendamento.spi.IAgendamentoRepositorio;
import br.com.cesbank.cesbank.dominio.agendamentos.ocorrenciaexecucao.spi.IOcorrenciaExecucaoRepositorio;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(
    properties = {
      "spring.datasource.url=${cesbank.test.datasource.url:jdbc:h2:mem:f004-contexto;DB_CLOSE_DELAY=-1}",
      "spring.datasource.username=${cesbank.test.datasource.username:sa}",
      "spring.datasource.password=${cesbank.test.datasource.password:}",
      "spring.jpa.hibernate.ddl-auto=create-drop",
      "cesbank.agendamentos.ativo=false"
    })
class AgendamentoContextoTest {
  @Autowired org.springframework.transaction.PlatformTransactionManager transacoes;
  @Autowired org.springframework.jdbc.core.JdbcTemplate jdbc;
  @Autowired br.com.cesbank.cesbank.aplicacao.agendamentos.agendamento.spi.IAvisoAgendamento avisos;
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
    assertThrows(
        dev.sauloaraujo.d5.framework.dominio.spi.NaoAutenticadoExcecao.class,
        () -> dominio.clienteAutenticado());
  }

  @Test
  @org.springframework.security.test.context.support.WithMockUser(
      username = "u",
      authorities = "USUARIO")
  void identidadeIntegradaUsaClienteDaSessao() {
    assertEquals("u", dominio.clienteAutenticado());
  }

  private br.com.cesbank.cesbank.dominio.agendamentos.ocorrenciaexecucao.OcorrenciaExecucao
      criarFalha() {
    var dia = java.time.LocalDate.of(2026, 12, 1);
    var serie =
        series.incluir(
            new br.com.cesbank.cesbank.dominio.agendamentos.agendamento.Agendamento(
                java.util.Optional.empty(),
                "u",
                "1",
                java.util.UUID.randomUUID().toString(),
                "aviso-integrado",
                new br.com.cesbank.cesbank.dominio.agendamentos.agendamento.RegraRecorrencia(
                    dia,
                    br.com.cesbank.cesbank.dominio.agendamentos.agendamento.Frequencia.AVULSA,
                    java.util.Optional.empty(),
                    java.util.Optional.empty(),
                    false),
                false));
    return ocorrencias.incluir(
        new br.com.cesbank.cesbank.dominio.agendamentos.ocorrenciaexecucao.OcorrenciaExecucao(
            java.util.Optional.empty(),
            serie.getIdentificador().orElseThrow(),
            1,
            java.util.UUID.randomUUID().toString(),
            dia,
            dia,
            new br.com.cesbank.cesbank.dominio.agendamentos.ocorrenciaexecucao.DadosPagamento(
                br.com.cesbank.cesbank.dominio.agendamentos.ocorrenciaexecucao.TipoPagamento.PIX,
                "destino",
                new java.math.BigDecimal("10.00")),
            br.com.cesbank.cesbank.dominio.agendamentos.ocorrenciaexecucao.SituacaoOcorrencia
                .FALHADA,
            java.util.List.of(),
            java.time.Instant.parse("2026-12-01T03:00:00Z"),
            java.util.Optional.empty(),
            false));
  }

  @Test
  void avisoInternoPersisteUmaVezMesmoSemProvedorFinanceiro() {
    long antes = jdbc.queryForObject("select count(*) from NCL_NOTIFICACAO_CLIENTE", Long.class);
    new org.springframework.transaction.support.TransactionTemplate(transacoes)
        .executeWithoutResult(
            t -> {
              var o = criarFalha();
              var servico =
                  new br.com.cesbank.cesbank.aplicacao.agendamentos.agendamento
                      .ProcessamentoAgendamentoServico(
                      series,
                      ocorrencias,
                      java.util.Optional.empty(),
                      avisos,
                      new br.com.cesbank.cesbank.dominio.agendamentos.ocorrenciaexecucao
                          .PoliticaTentativas(3, 60));
              var agora = java.time.Instant.parse("2026-12-05T12:00:00Z");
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
            new org.springframework.transaction.support.TransactionTemplate(transacoes)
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
