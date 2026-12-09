package br.com.cesbank.cesbank.ui.backend.documentacaobancaria.solicitacaoemissao;

import static org.junit.jupiter.api.Assertions.*;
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
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.spi.IContaBancariaRepositorio;
import com.jayway.jsonpath.JsonPath;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;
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
      "cesbank.documentacao.expiracao-ativa=false"
    })
class DocumentoContextoTest {
  @Autowired SolicitacaoEmissaoServico dominio;
  @Autowired IEmissorArquivo emissor;
  @Autowired SolicitacaoEmissaoControlador controlador;
  @Autowired WebApplicationContext contexto;
  @Autowired IContaBancariaRepositorio contas;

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
    var conta = contas.buscarPorDadosBancarios(DadosBancarios.cesbank("0001", "1000000001"))
        .getIdentificador().orElseThrow();
    var base = "/backend/documentacaobancaria/solicitacao-emissao";
    var corpo = """
        {"conta":"%s","tipos":["PIX"],"natureza":"DEBITO","formato":"PDF"}
        """.formatted(conta);
    var resposta = mvc.perform(post(base + "/exportar").with(httpBasic("u", "u")).with(csrf())
            .contentType("application/json").content(corpo))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.situacao").value("GERADA"))
        .andReturn().getResponse().getContentAsString();
    String id = JsonPath.read(resposta, "$.identificador");

    mvc.perform(get(base + "/" + id + "/visualizacao").with(httpBasic("u", "u")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.filtro.tipos[0]").value("PIX"))
        .andExpect(jsonPath("$.filtro.natureza").value("DEBITO"));
    var download = mvc.perform(get(base + "/" + id + "/arquivo").with(httpBasic("u", "u")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.tipoConteudo").value("application/pdf"))
        .andReturn().getResponse().getContentAsString();
    String conteudo = JsonPath.read(download, "$.conteudoBase64");
    assertEquals("%PDF-", new String(Base64.getDecoder().decode(conteudo), 0, 5,
        StandardCharsets.US_ASCII));
    mvc.perform(get(base + "/" + id + "/arquivo").with(httpBasic("a", "a")))
        .andExpect(status().isNotFound());
  }
}
