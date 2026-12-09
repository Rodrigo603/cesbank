package br.com.cesbank.cesbank.ui.backend.operacoesbancarias.transferencia;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.cesbank.cesbank.aplicacao.operacoesbancarias.transferencia.ExecucaoTransferenciaAgendada;
import br.com.cesbank.cesbank.dominio.agendamentos.ocorrenciaexecucao.DadosPagamento;
import br.com.cesbank.cesbank.dominio.agendamentos.ocorrenciaexecucao.ResultadoExecucao;
import br.com.cesbank.cesbank.dominio.agendamentos.ocorrenciaexecucao.TipoPagamento;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.ContaBancariaIdentificador;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.DadosBancarios;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.spi.IContaBancariaRepositorio;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.limitesconta.SituacaoAlteracaoLimites;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.limitesconta.spi.ILimitesContaRepositorio;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.TransferenciaServico;
import br.com.cesbank.cesbank.infraestrutura.contestacoes.contestacao.INotificacaoClienteRepositorioJpa;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest(
    properties = {
      "spring.datasource.url=jdbc:h2:mem:f002-limites-f7;DB_CLOSE_DELAY=-1",
      "spring.datasource.username=sa",
      "spring.datasource.password=",
      "spring.jpa.hibernate.ddl-auto=create-drop",
      "cesbank.agendamentos.ativo=false"
    })
class LimitesF7TransferenciaContextoTest {
  static final Instant TARDE = Instant.parse("2026-12-08T17:00:00Z");
  static final String BASE = "/backend/operacoesbancarias/limites-conta/";
  static final Pattern CODIGO = Pattern.compile("limites: ([0-9]{6})\\.");

  @Autowired WebApplicationContext contexto;
  @Autowired IContaBancariaRepositorio contas;
  @Autowired ILimitesContaRepositorio limites;
  @Autowired INotificacaoClienteRepositorioJpa avisos;
  @Autowired TransferenciaServico transferencias;
  @Autowired PlatformTransactionManager gerenciador;

  MockMvc http;

  @BeforeEach
  void preparar() {
    SecurityContextHolder.clearContext();
    http = MockMvcBuilders.webAppContextSetup(contexto)
        .apply(SecurityMockMvcConfigurers.springSecurity())
        .build();
  }

  String conta(String numero) {
    return contas.buscarPorDadosBancarios(DadosBancarios.cesbank("0001", numero))
        .getIdentificador().orElseThrow().toString();
  }

  MockHttpServletRequestBuilder comSessao(MockHttpServletRequestBuilder pedido) {
    return pedido
        .with(SecurityMockMvcRequestPostProcessors.user("u")
            .authorities(new SimpleGrantedAuthority("USUARIO")))
        .with(SecurityMockMvcRequestPostProcessors.csrf());
  }

  String identificadorLimites(String conta) throws Exception {
    var corpo = http.perform(comSessao(get(BASE + conta + "/visualizacao")))
        .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
    var m = Pattern.compile("\"identificador\"\\s*:\\s*\"([^\"]+)\"").matcher(corpo);
    assertTrue(m.find(), corpo);
    return m.group(1);
  }

  void solicitar(String conta, String diario, String porTransacao, String noturno, String saque)
      throws Exception {
    var corpo = "{\"diario\":{\"valor\":\"" + diario + "\",\"moeda\":\"BRL\"},"
        + "\"porTransacao\":{\"valor\":\"" + porTransacao + "\",\"moeda\":\"BRL\"},"
        + "\"noturno\":{\"valor\":\"" + noturno + "\",\"moeda\":\"BRL\"},"
        + "\"saque\":{\"valor\":\"" + saque + "\",\"moeda\":\"BRL\"}}";
    http.perform(comSessao(post(BASE + conta + "/solicitar")
            .contentType(MediaType.APPLICATION_JSON).content(corpo)))
        .andExpect(status().isOk());
  }

  int confirmar(String identificador, String codigo) throws Exception {
    return http.perform(comSessao(post(BASE + identificador + "/confirmar")
            .contentType(MediaType.APPLICATION_JSON).content("{\"codigo\":\"" + codigo + "\"}")))
        .andReturn().getResponse().getStatus();
  }

  String codigoEntregue() {
    var aviso = avisos.findTop20ByClienteOrderByMomentoDescIdentificadorDesc("u").getFirst();
    var m = CODIGO.matcher(aviso.getMensagem());
    assertTrue(m.find(), aviso.getMensagem());
    return m.group(1);
  }

  static String outro(String codigo) {
    return codigo.equals("000000") ? "111111" : "000000";
  }

  ResultadoExecucao transferir(String valor) {
    var pagamento = new DadosPagamento(TipoPagamento.TRANSFERENCIA,
        "f2:conta:" + DadosBancarios.INSTITUICAO_CESBANK + ":0001:2000000001",
        new BigDecimal(valor));
    return new TransactionTemplate(gerenciador).execute(estado ->
        new ExecucaoTransferenciaAgendada(transferencias).executar("u", conta("1000000001"),
            pagamento, UUID.randomUUID().toString(), TARDE));
  }

  @Test
  void reducaoConfirmadaPeloCodigoEntregueValeNaTransferenciaEAumentoAguardaCarencia()
      throws Exception {
    var conta = conta("1000000001");
    var id = identificadorLimites(conta);

    solicitar(conta, "6000.00", "500.00", "500.00", "1000.00");
    var codigo = codigoEntregue();
    assertTrue(confirmar(id, outro(codigo)) >= 400);
    assertEquals(200, confirmar(id, codigo));
    assertTrue(confirmar(id, codigo) >= 400);

    var vigentes = limites.buscarPorConta(new ContaBancariaIdentificador(conta)).getValoresVigentes();
    assertEquals(0, new BigDecimal("500.00").compareTo(vigentes.porTransacao().valor()));
    var recusada = transferir("600.00");
    assertEquals("TEMPORARIO", recusada.resultado());
    assertTrue(recusada.motivo().contains("LimitePorTransacaoExcedido"), recusada.motivo());
    assertEquals("CONFIRMADO", transferir("400.00").resultado());

    solicitar(conta, "6000.00", "2000.00", "500.00", "1000.00");
    assertEquals(200, confirmar(id, codigoEntregue()));
    var registro = limites.buscarPorConta(new ContaBancariaIdentificador(conta));
    assertEquals(0, new BigDecimal("500.00")
        .compareTo(registro.getValoresVigentes().porTransacao().valor()));
    var aumento = registro.getAlteracoes().getLast();
    assertEquals(SituacaoAlteracaoLimites.PENDENTE, aumento.situacao());
    assertTrue(aumento.confirmada());
    var carencia = Duration.between(aumento.solicitadaEm(), aumento.vigenciaEm().orElseThrow());
    assertTrue(carencia.compareTo(Duration.ofHours(24)) >= 0, carencia.toString());
    assertTrue(carencia.compareTo(Duration.ofHours(24).plusMinutes(1)) < 0, carencia.toString());
    assertEquals("TEMPORARIO", transferir("600.00").resultado());
  }

  @Test
  void codigoEncerradoAposCincoTentativasErradas() throws Exception {
    var conta = conta("1000000002");
    var id = identificadorLimites(conta);
    solicitar(conta, "6000.00", "500.00", "500.00", "1000.00");
    var codigo = codigoEntregue();

    for (var i = 0; i < 5; i++) assertTrue(confirmar(id, outro(codigo)) >= 400);

    assertTrue(confirmar(id, codigo) >= 400);
    var vigentes = limites.buscarPorConta(new ContaBancariaIdentificador(conta)).getValoresVigentes();
    assertEquals(0, new BigDecimal("10000.00").compareTo(vigentes.porTransacao().valor()));
  }
}
