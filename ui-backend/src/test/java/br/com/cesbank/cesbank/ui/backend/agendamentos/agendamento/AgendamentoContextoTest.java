package br.com.cesbank.cesbank.ui.backend.agendamentos.agendamento;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mockStatic;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
import br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix.ChavePix;
import br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix.MotivoOperacaoChavePix;
import br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix.TipoChavePix;
import br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix.VinculoChavePix;
import br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix.spi.IVinculoChavePixRepositorio;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.BoletoIdentificador;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.spi.IBoletoRepositorio;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.ContaBancaria;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.DadosBancarios;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.Dinheiro;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.spi.IContaBancariaRepositorio;
import com.jayway.jsonpath.JsonPath;
import dev.sauloaraujo.d5.framework.dominio.spi.NaoAutenticadoExcecao;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest(
    properties = {
      "spring.datasource.url=${cesbank.test.datasource.url:jdbc:h2:mem:f004-contexto;DB_CLOSE_DELAY=-1}",
      "spring.datasource.username=${cesbank.test.datasource.username:sa}",
      "spring.datasource.password=${cesbank.test.datasource.password:}",
      "spring.jpa.hibernate.ddl-auto=create-drop",
      "cesbank.agendamentos.ativo=false",
      "cesbank.boleto.registro-arquivo=classpath:f003-integracao.csv"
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
  @Autowired IContaBancariaRepositorio contas;
  @Autowired IBoletoRepositorio boletos;
  @Autowired IVinculoChavePixRepositorio chaves;
  @Autowired WebApplicationContext contexto;

  @ParameterizedTest
  @EnumSource(value = TipoPagamento.class, names = {"PIX", "TRANSFERENCIA"})
  void agendaPorHttpEExecutaTransferenciaUmaVezNaData(TipoPagamento tipo) throws Exception {
    var mvc = MockMvcBuilders.webAppContextSetup(contexto).apply(springSecurity()).build();
    var origem = contas.buscarPorDadosBancarios(DadosBancarios.cesbank("0001", "1000000001"));
    var conta = origem.getIdentificador().orElseThrow();
    var requisicao = UUID.randomUUID();
    var corpo =
        """
        {"requisicao":"%s","conta":"%s","tipo":"%s","destino":"%s",
         "valor":"75.00","data":"2026-12-10","frequencia":"AVULSA","diaUtilAnterior":false}
        """;
    var base = "/backend/agendamentos/agendamento";
    var agora = Instant.parse("2026-12-09T13:00:00Z");
    var dataExecucao = Instant.parse("2026-12-10T13:00:00Z");
    var recebedora = contas.buscarPorDadosBancarios(DadosBancarios.cesbank("0001", "2000000001"));
    var recebedoraId = recebedora.getIdentificador().orElseThrow();
    String destino = "f2:conta:12345678:0001:2000000001";
    if (tipo == TipoPagamento.PIX) {
      var chave = new ChavePix(TipoChavePix.ALEATORIA, UUID.randomUUID().toString());
      var vinculo =
          VinculoChavePix.novo(
              recebedora.getCliente(),
              recebedoraId.toString(),
              chave,
              MotivoOperacaoChavePix.SOLICITADO_PELO_USUARIO,
              Optional.empty(),
              UUID.randomUUID().toString(),
              agora);
      new TransactionTemplate(transacoes).executeWithoutResult(t -> chaves.incluir(vinculo));
      destino = "f2:pix:EVP:" + chave.valor();
    }

    try (var relogio = mockStatic(Instant.class, CALLS_REAL_METHODS)) {
      relogio.when(Instant::now).thenReturn(agora);
      mvc.perform(
              post(base + "/programar")
                  .with(httpBasic("u", "u"))
                  .with(csrf())
                  .contentType("application/json")
                  .content(corpo.formatted(requisicao, conta, tipo, "f2:conta:invalida")))
          .andExpect(status().isUnprocessableContent());

      var resposta =
          mvc.perform(
                  post(base + "/programar")
                      .with(httpBasic("u", "u"))
                      .with(csrf())
                      .contentType("application/json")
                      .content(corpo.formatted(requisicao, conta, tipo, destino)))
              .andExpect(status().isOk())
              .andReturn()
              .getResponse()
              .getContentAsString();
      String id = JsonPath.read(resposta, "$.identificador");
      executor.varrer();
      assertEquals(origem.getSaldo(), contas.buscarPorIdentificador(conta).getSaldo());

      relogio.when(Instant::now).thenReturn(dataExecucao);
      executor.varrer();
      executor.varrer();
      assertEquals(
          origem.getSaldo().subtrair(Dinheiro.reais("75.00")),
          contas.buscarPorIdentificador(conta).getSaldo());
      assertEquals(
          recebedora.getSaldo().somar(Dinheiro.reais("75.00")),
          contas.buscarPorIdentificador(recebedoraId).getSaldo());
      mvc.perform(get(base + "/" + id + "/visualizacao").with(httpBasic("u", "u")))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.ocorrencias[0].situacao").value("EXECUTADA"))
          .andExpect(jsonPath("$.ocorrencias[0].transacao").isNotEmpty());
      mvc.perform(get(base + "/" + id + "/visualizacao").with(httpBasic("a", "a")))
          .andExpect(status().isNotFound());
    }
  }

  @Test
  void boletoSemSaldoEsgotaTentativasSemLiquidarEConfirmaUmUnicoAviso() throws Exception {
    var mvc = MockMvcBuilders.webAppContextSetup(contexto).apply(springSecurity()).build();
    var boleto = "31000000-0000-4000-8000-000000000003";
    var modelo = contas.buscarPorDadosBancarios(DadosBancarios.cesbank("0001", "1000000001"));
    var saldoZero = Dinheiro.zero(Dinheiro.REAL);
    var conta =
        new TransactionTemplate(transacoes)
            .execute(
                t ->
                    contas.incluir(
                        new ContaBancaria(
                            Optional.empty(),
                            modelo.getCliente(),
                            DadosBancarios.cesbank("0001", "1000000003"),
                            modelo.getTipoConta(),
                            modelo.getTitular(),
                            true,
                            saldoZero,
                            saldoZero,
                            modelo.getLimites(),
                            Optional.empty())));
    var contaId = conta.getIdentificador().orElseThrow();
    var agora = Instant.parse("2026-12-09T13:00:00Z");
    var primeira = Instant.parse("2026-12-10T13:00:00Z");
    var segunda = primeira.plus(1, ChronoUnit.HOURS);
    var terceira = segunda.plus(1, ChronoUnit.HOURS);
    var totalAvisos = contarAvisos();

    try (var relogio = mockStatic(Instant.class, CALLS_REAL_METHODS)) {
      relogio.when(Instant::now).thenReturn(agora);
      var resposta =
          mvc.perform(
                  post("/backend/operacoesbancarias/boleto/" + boleto + "/agendar")
                      .with(httpBasic("u", "u"))
                      .with(csrf())
                      .contentType("application/json")
                      .content(
                          """
                          {"requisicao":"%s","conta":"%s","dataExecucao":"2026-12-10"}
                          """.formatted(UUID.randomUUID(), contaId)))
              .andExpect(status().isOk())
              .andExpect(jsonPath("$.situacao").value("PROGRAMADO"))
              .andReturn()
              .getResponse()
              .getContentAsString();
      String id = JsonPath.read(resposta, "$.agendamento");

      relogio.when(Instant::now).thenReturn(primeira);
      executor.varrer();
      executor.varrer();
      verificarOcorrencia(mvc, id, 1, "PENDENTE", false);

      relogio.when(Instant::now).thenReturn(segunda);
      executor.varrer();
      verificarOcorrencia(mvc, id, 2, "PENDENTE", false);
      assertEquals(totalAvisos, contarAvisos());

      relogio.when(Instant::now).thenReturn(terceira);
      executor.varrer();
      verificarOcorrencia(mvc, id, 3, "FALHADA", false);
      executor.varrer();
      executor.varrer();
      verificarOcorrencia(mvc, id, 3, "FALHADA", true);
      assertEquals(totalAvisos + 1, contarAvisos());
      assertEquals(saldoZero, contas.buscarPorIdentificador(contaId).getSaldo());
      assertTrue(
          boletos.buscarPorIdentificador(new BoletoIdentificador(boleto)).getPagamento().isEmpty());
    }
  }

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

  private void verificarOcorrencia(
      MockMvc mvc, String id, int tentativas, String situacao, boolean avisoConfirmado)
      throws Exception {
    mvc.perform(
            get("/backend/agendamentos/agendamento/" + id + "/visualizacao")
                .with(httpBasic("u", "u")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.ocorrencias[0].situacao").value(situacao))
        .andExpect(jsonPath("$.ocorrencias[0].tentativas.length()").value(tentativas))
        .andExpect(jsonPath("$.ocorrencias[0].transacao").doesNotExist())
        .andExpect(jsonPath("$.ocorrencias[0].avisoConfirmado").value(avisoConfirmado));
  }

  private long contarAvisos() {
    return jdbc.queryForObject("select count(*) from NCL_NOTIFICACAO_CLIENTE", Long.class);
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
}
