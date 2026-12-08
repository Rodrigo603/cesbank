package br.com.cesbank.cesbank.ui.backend.favoritos.favorito;

import static org.junit.jupiter.api.Assertions.*;

import br.com.cesbank.cesbank.dominio.favoritos.favorito.FavoritoServico;
import br.com.cesbank.cesbank.dominio.favoritos.favorito.spi.IFavoritoRepositorio;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(
    properties = {
      "spring.datasource.url=${cesbank.test.datasource.url:jdbc:h2:mem:f008-contexto;DB_CLOSE_DELAY=-1}",
      "spring.datasource.username=${cesbank.test.datasource.username:sa}",
      "spring.datasource.password=${cesbank.test.datasource.password:}",
      "spring.jpa.hibernate.ddl-auto=create-drop",
      "cesbank.agendamentos.ativo=false"
    })
class FavoritoContextoTest {
  @Autowired org.springframework.web.context.WebApplicationContext contexto;

  @Autowired
  br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.spi.IContaBancariaRepositorio
      contas;

  @Autowired FavoritoServico dominio;
  @Autowired IFavoritoRepositorio repositorio;
  @Autowired FavoritoControlador controlador;

  @Test
  void registraComponentesSemSimularIntegracoes() {
    assertNotNull(repositorio);
    assertNotNull(controlador);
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

  private org.springframework.test.web.servlet.MockMvc http() {
    return org.springframework.test.web.servlet.setup.MockMvcBuilders.webAppContextSetup(contexto)
        .apply(
            org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers
                .springSecurity())
        .build();
  }

  private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder pedido(
      String url, String corpo) {
    return org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post(url)
        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
        .content(corpo)
        .with(
            org.springframework.security.test.web.servlet.request
                .SecurityMockMvcRequestPostProcessors.user("u")
                .authorities(
                    new org.springframework.security.core.authority.SimpleGrantedAuthority(
                        "USUARIO")))
        .with(
            org.springframework.security.test.web.servlet.request
                .SecurityMockMvcRequestPostProcessors.csrf());
  }

  private String campo(String json, String nome) {
    var padrao =
        java.util.regex.Pattern.compile("\"" + nome + "\"\\s*:\\s*\"([^\"]+)\"").matcher(json);
    assertTrue(padrao.find(), json);
    return padrao.group(1);
  }

  @Test
  void permissoesPropriasDoMenuRespeitamPapelESessao() throws Exception {
    var mvc = http();
    for (var base :
        java.util.List.of(
            "agendamentos/agendamento",
            "favoritos/favorito",
            "documentacaobancaria/solicitacao-emissao")) {
      var url = "/backend/" + base + "/autorizacoes";
      mvc.perform(
              org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(url)
                  .with(
                      org.springframework.security.test.web.servlet.request
                          .SecurityMockMvcRequestPostProcessors.user("u")
                          .authorities(
                              new org.springframework.security.core.authority
                                  .SimpleGrantedAuthority("USUARIO"))))
          .andExpect(
              org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk())
          .andExpect(
              org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.buscar")
                  .value(true));
      mvc.perform(
              org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(url)
                  .with(
                      org.springframework.security.test.web.servlet.request
                          .SecurityMockMvcRequestPostProcessors.user("outro")
                          .authorities(
                              new org.springframework.security.core.authority
                                  .SimpleGrantedAuthority("SEM_PERMISSAO"))))
          .andExpect(
              org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk())
          .andExpect(
              org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.buscar")
                  .value(false));
      mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(url))
          .andExpect(
              org.springframework.test.web.servlet.result.MockMvcResultMatchers.status()
                  .isUnauthorized());
    }
  }

  private String cadastrar(
      org.springframework.test.web.servlet.MockMvc mvc, String numero, String documento)
      throws Exception {
    var corpo =
        """
        {"apelido":"Teste-%s","destino":{"tipo":"CONTA","instituicao":"12345678","agencia":"0001","conta":"%s","documento":"%s"}}
        """
            .formatted(java.util.UUID.randomUUID(), numero, documento);
    return campo(
        mvc.perform(pedido("/backend/favoritos/favorito/cadastrar", corpo))
            .andExpect(
                org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString(),
        "identificador");
  }

  @Test
  void httpIntegraFavoritoTransferenciaRealESegundaViaSemDuplicarDebito() throws Exception {
    var mvc = http();
    var origem =
        contas.buscarPorDadosBancarios(
            br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.DadosBancarios.cesbank(
                "0001", "1000000001"));
    var saldoAntes = origem.getSaldo();
    var contaId = origem.getIdentificador().orElseThrow().toString();
    var id = cadastrar(mvc, "3000000001", "11144477735");
    var base = "/backend/favoritos/favorito/" + id + "/transferencia";
    mvc.perform(pedido(base + "/previsualizar", "{\"contaOrigem\":\"" + contaId + "\"}"))
        .andExpect(
            org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk())
        .andExpect(
            org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.invalido")
                .value(false));
    var corpo =
        """
        {"idRequisicao":"%s","contaOrigem":"%s","valor":{"valor":"150.50","moeda":"BRL"},"confirmado":true,
         "destinoConfirmado":{"destino":{"tipo":"CONTA","instituicao":"12345678","agencia":"0001","conta":"3000000001","documento":"11144477735"},
         "identificadorDestino":"12345678:0001:3000000001","nomeTitular":null}}
        """
            .formatted(java.util.UUID.randomUUID(), contaId);
    var resposta =
        mvc.perform(pedido(base + "/confirmar", corpo))
            .andExpect(
                org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk())
            .andExpect(
                org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath(
                        "$.situacao")
                    .value("EFETIVADA"))
            .andReturn()
            .getResponse()
            .getContentAsString();
    var transacao = campo(resposta, "identificador");
    mvc.perform(pedido(base + "/confirmar", corpo))
        .andExpect(
            org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk())
        .andExpect(
            org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath(
                    "$.identificador")
                .value(transacao));
    assertEquals(
        saldoAntes.subtrair(
            br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.Dinheiro.reais(
                "150.50")),
        contas.buscarPorIdentificador(origem.getIdentificador().orElseThrow()).getSaldo());
    var documento =
        mvc.perform(
                pedido(
                    "/backend/documentacaobancaria/solicitacao-emissao/segunda-via",
                    "{\"conta\":\""
                        + contaId
                        + "\",\"transacao\":\""
                        + transacao
                        + "\",\"formato\":\"CSV\"}"))
            .andExpect(
                org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk())
            .andExpect(
                org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath(
                        "$.situacao")
                    .value("GERADA"))
            .andReturn()
            .getResponse()
            .getContentAsString();
    var download =
        mvc.perform(
                org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(
                        "/backend/documentacaobancaria/solicitacao-emissao/"
                            + campo(documento, "identificador")
                            + "/arquivo")
                    .with(
                        org.springframework.security.test.web.servlet.request
                            .SecurityMockMvcRequestPostProcessors.user("u")
                            .authorities(
                                new org.springframework.security.core.authority
                                    .SimpleGrantedAuthority("USUARIO"))))
            .andExpect(
                org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();
    var csv =
        new String(
            java.util.Base64.getDecoder().decode(campo(download, "conteudoBase64")),
            java.nio.charset.StandardCharsets.UTF_8);
    assertTrue(csv.contains("SEGUNDA VIA DE COMPROVANTE"));
    assertTrue(csv.contains(transacao));
    assertFalse(csv.contains("11144477735"));
    assertEquals(
        saldoAntes.subtrair(
            br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.Dinheiro.reais(
                "150.50")),
        contas.buscarPorIdentificador(origem.getIdentificador().orElseThrow()).getSaldo());
  }

  @Test
  void httpDestinoInexistenteInvalidaEConfirmaEstadoEmOutraRequisicao() throws Exception {
    var mvc = http();
    var id = cadastrar(mvc, "9999999999", "52998224725");
    mvc.perform(
            pedido(
                "/backend/favoritos/favorito/" + id + "/transferencia/previsualizar",
                "{\"contaOrigem\":\"1\"}"))
        .andExpect(
            org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk())
        .andExpect(
            org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.invalido")
                .value(true));
    mvc.perform(
            org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(
                    "/backend/favoritos/favorito/" + id + "/alteracao")
                .with(
                    org.springframework.security.test.web.servlet.request
                        .SecurityMockMvcRequestPostProcessors.user("u")
                        .authorities(
                            new org.springframework.security.core.authority.SimpleGrantedAuthority(
                                "USUARIO"))))
        .andExpect(
            org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk())
        .andExpect(
            org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath(
                    "$.agregado.invalido")
                .value(true));
  }
}
