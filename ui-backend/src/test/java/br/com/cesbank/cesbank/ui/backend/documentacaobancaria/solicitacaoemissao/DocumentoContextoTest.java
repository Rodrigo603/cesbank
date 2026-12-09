package br.com.cesbank.cesbank.ui.backend.documentacaobancaria.solicitacaoemissao;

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

import br.com.cesbank.cesbank.dominio.documentacaobancaria.solicitacaoemissao.SolicitacaoEmissaoServico;
import br.com.cesbank.cesbank.dominio.documentacaobancaria.solicitacaoemissao.spi.IEmissorArquivo;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.DadosBancarios;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.Dinheiro;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.spi.IContaBancariaRepositorio;
import br.com.cesbank.cesbank.ui.backend.agendamentos.agendamento.ExecutorAgendamentos;
import com.jayway.jsonpath.JsonPath;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest(
    properties = {
      "spring.datasource.url=${cesbank.test.datasource.url:jdbc:h2:mem:f014-contexto;DB_CLOSE_DELAY=-1}",
      "spring.datasource.username=${cesbank.test.datasource.username:sa}",
      "spring.datasource.password=${cesbank.test.datasource.password:}",
      "spring.jpa.hibernate.ddl-auto=create-drop",
      "spring.jpa.open-in-view=false",
      "cesbank.agendamentos.ativo=false",
      "cesbank.documentacao.expiracao-ativa=false",
      "cesbank.boleto.registro-arquivo=classpath:f003-integracao.csv"
    })
class DocumentoContextoTest {
  @Autowired SolicitacaoEmissaoServico dominio;
  @Autowired IEmissorArquivo emissor;
  @Autowired SolicitacaoEmissaoControlador controlador;
  @Autowired WebApplicationContext contexto;
  @Autowired IContaBancariaRepositorio contas;
  @Autowired ExecutorAgendamentos executor;
  @Autowired JdbcTemplate jdbc;

  @Autowired
  @Qualifier("descarteDocumentos")
  ScheduledTaskRegistrar descarte;

  @Test
  void registraComponentesEGeradorSemSimularIdentidade() {
    assertNotNull(emissor);
    assertNotNull(controlador);
    assertTrue(descarte.getScheduledTasks().isEmpty());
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

  @Test
  void consultaEBaixaExtratoComFiltrosPersistidosEmOutraRequisicao() throws Exception {
    var mvc = MockMvcBuilders.webAppContextSetup(contexto).apply(springSecurity()).build();
    var conta =
        contas
            .buscarPorDadosBancarios(DadosBancarios.cesbank("0001", "1000000001"))
            .getIdentificador()
            .orElseThrow();
    var base = "/backend/documentacaobancaria/solicitacao-emissao";
    var corpo =
        """
        {"conta":"%s","tipos":["PIX"],"natureza":"DEBITO","formato":"PDF"}
        """.formatted(conta);
    var resposta =
        mvc.perform(
                post(base + "/exportar")
                    .with(httpBasic("u", "u"))
                    .with(csrf())
                    .contentType("application/json")
                    .content(corpo))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.situacao").value("GERADA"))
            .andReturn()
            .getResponse()
            .getContentAsString();
    String id = JsonPath.read(resposta, "$.identificador");

    mvc.perform(get(base + "/" + id + "/visualizacao").with(httpBasic("u", "u")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.filtro.tipos[0]").value("PIX"))
        .andExpect(jsonPath("$.filtro.natureza").value("DEBITO"));
    var download =
        mvc.perform(get(base + "/" + id + "/arquivo").with(httpBasic("u", "u")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.tipoConteudo").value("application/pdf"))
            .andReturn()
            .getResponse()
            .getContentAsString();
    String conteudo = JsonPath.read(download, "$.conteudoBase64");

    assertEquals(
        "%PDF-",
        new String(Base64.getDecoder().decode(conteudo), 0, 5, StandardCharsets.US_ASCII));
    mvc.perform(get(base + "/" + id + "/arquivo").with(httpBasic("a", "a")))
        .andExpect(status().isNotFound());
  }

  @Test
  void reemiteBoletoEmPdfECsvComDadosOriginaisDaLiquidacao() throws Exception {
    var mvc = MockMvcBuilders.webAppContextSetup(contexto).apply(springSecurity()).build();
    var pagadora = contas.buscarPorDadosBancarios(DadosBancarios.cesbank("0001", "1000000001"));
    var conta = pagadora.getIdentificador().orElseThrow();
    var outraConta =
        contas
            .buscarPorDadosBancarios(DadosBancarios.cesbank("0001", "1000000002"))
            .getIdentificador()
            .orElseThrow();
    var base = "/backend/documentacaobancaria/solicitacao-emissao";
    var boleto = "/backend/operacoesbancarias/boleto/31000000-0000-4000-8000-000000000003";
    var titularOriginal = pagadora.getTitular().nome();
    var programadoEm = Instant.parse("2026-12-09T13:00:00Z");
    var liquidadoEm = Instant.parse("2026-12-10T13:42:17Z");
    var emitidoEm = Instant.parse("2026-12-11T15:00:00Z");

    try (var relogio = mockStatic(Instant.class, CALLS_REAL_METHODS)) {
      relogio.when(Instant::now).thenReturn(programadoEm);
      mvc.perform(
              post(boleto + "/agendar")
                  .with(httpBasic("u", "u"))
                  .with(csrf())
                  .contentType("application/json")
                  .content(
                      """
                      {"requisicao":"%s","conta":"%s","dataExecucao":"2026-12-10"}
                      """.formatted(UUID.randomUUID(), conta)))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.situacao").value("PROGRAMADO"));

      relogio.when(Instant::now).thenReturn(liquidadoEm);
      executor.varrer();
      executor.varrer();
      var comprovante =
          mvc.perform(get(boleto + "/comprovante").with(httpBasic("u", "u")))
              .andExpect(status().isOk())
              .andExpect(jsonPath("$.valorPago").value("80.00"))
              .andReturn()
              .getResponse()
              .getContentAsString();
      String autenticacao = JsonPath.read(comprovante, "$.codigoAutenticacao");
      String linhaDigitavel = JsonPath.read(comprovante, "$.linhaDigitavel");

      relogio.when(Instant::now).thenReturn(emitidoEm);
      var extrato =
          mvc.perform(
                  post(base + "/visualizar-extrato")
                      .with(httpBasic("u", "u"))
                      .with(csrf())
                      .contentType("application/json")
                      .content(
                          """
                          {"conta":"%s","inicio":"2026-12-10","fim":"2026-12-10","tipos":["BOLETO"],"formato":"PDF"}
                          """.formatted(conta)))
              .andExpect(status().isOk())
              .andExpect(jsonPath("$.lancamentos.length()").value(1))
              .andReturn()
              .getResponse()
              .getContentAsString();
      String referencia = JsonPath.read(extrato, "$.lancamentos[0].identificador");
      assertTrue(referencia.startsWith("BOLETO:"));

      jdbc.update(
          "update CBA_CONTA_BANCARIA set CBA_TITULAR_NOME = ? where CBA_ID = ?",
          "Titular atualizado depois do pagamento",
          Long.valueOf(conta.toString()));
      try {
        var csv = reemitir(mvc, base, conta.toString(), referencia, "CSV", "text/csv; charset=UTF-8");
        var textoCsv = new String(csv, StandardCharsets.UTF_8);
        assertTrue(textoCsv.contains("10/12/2026 10:42:17"));
        assertTrue(textoCsv.contains("11/12/2026 12:00:00"));
        assertTrue(textoCsv.contains(titularOriginal));
        assertFalse(textoCsv.contains("Titular atualizado depois do pagamento"));
        assertTrue(textoCsv.contains("Beneficiária de teste"));
        assertTrue(textoCsv.contains(linhaDigitavel));
        assertTrue(textoCsv.contains(autenticacao));
        assertTrue(textoCsv.contains("Valor nominal: 80.00 | Multa: 0.00 | Juros: 0.00 | Desconto: 0.00"));

        var pdf = reemitir(mvc, base, conta.toString(), referencia, "PDF", "application/pdf");
        try (var documento = Loader.loadPDF(pdf)) {
          var textoPdf = new PDFTextStripper().getText(documento);
          assertTrue(textoPdf.contains("SEGUNDA VIA DE COMPROVANTE"));
          assertTrue(textoPdf.contains(autenticacao));
          assertTrue(textoPdf.contains("10/12/2026 10:42:17"));
        }

        var pedido =
            """
            {"conta":"%s","transacao":"%s","formato":"CSV"}
            """;
        mvc.perform(
                post(base + "/segunda-via")
                    .with(httpBasic("u", "u"))
                    .with(csrf())
                    .contentType("application/json")
                    .content(pedido.formatted(outraConta, referencia)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.situacao").value("FALHADA"));
        mvc.perform(
                post(base + "/segunda-via")
                    .with(httpBasic("a", "a"))
                    .with(csrf())
                    .contentType("application/json")
                    .content(pedido.formatted(conta, referencia)))
            .andExpect(status().isNotFound());
        assertEquals(
            pagadora.getSaldo().subtrair(Dinheiro.reais("80.00")),
            contas.buscarPorIdentificador(conta).getSaldo());

        // Simula um pagamento da versão anterior, sem os campos históricos da conta.
        assertEquals(
            1,
            jdbc.update(
                """
                update PAB_PAGAMENTO_BOLETO
                set PAB_AGENCIA_ORIGINAL = null, PAB_NUMERO_CONTA_ORIGINAL = null, PAB_TITULAR_ORIGINAL = null
                where PAB_CODIGO_AUTENTICACAO = ?
                """,
                autenticacao));
        mvc.perform(
                post(base + "/segunda-via")
                    .with(httpBasic("u", "u"))
                    .with(csrf())
                    .contentType("application/json")
                    .content(pedido.formatted(conta, referencia)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.situacao").value("FALHADA"));
        var comprovanteAposEmissoes =
            mvc.perform(get(boleto + "/comprovante").with(httpBasic("u", "u")))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        assertEquals(comprovante, comprovanteAposEmissoes);
      } finally {
        jdbc.update(
            "update CBA_CONTA_BANCARIA set CBA_TITULAR_NOME = ? where CBA_ID = ?",
            titularOriginal,
            Long.valueOf(conta.toString()));
      }
    }
  }

  private byte[] reemitir(
      MockMvc mvc, String base, String conta, String referencia, String formato, String tipoConteudo)
      throws Exception {
    var pedido =
        """
        {"conta":"%s","transacao":"%s","formato":"%s"}
        """.formatted(conta, referencia, formato);
    var emissao =
        mvc.perform(
                post(base + "/segunda-via")
                    .with(httpBasic("u", "u"))
                    .with(csrf())
                    .contentType("application/json")
                    .content(pedido))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.situacao").value("GERADA"))
            .andReturn()
            .getResponse()
            .getContentAsString();
    String id = JsonPath.read(emissao, "$.identificador");
    var download =
        mvc.perform(get(base + "/" + id + "/arquivo").with(httpBasic("u", "u")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.tipoConteudo").value(tipoConteudo))
            .andReturn()
            .getResponse()
            .getContentAsString();
    String conteudo = JsonPath.read(download, "$.conteudoBase64");
    return Base64.getDecoder().decode(conteudo);
  }
}
