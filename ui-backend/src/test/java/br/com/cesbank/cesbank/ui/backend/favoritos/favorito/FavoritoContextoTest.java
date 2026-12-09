package br.com.cesbank.cesbank.ui.backend.favoritos.favorito;

import static org.junit.jupiter.api.Assertions.*;

import br.com.cesbank.cesbank.dominio.favoritos.favorito.FavoritoServico;
import br.com.cesbank.cesbank.dominio.favoritos.favorito.spi.IFavoritoRepositorio;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.DadosBancarios;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.Dinheiro;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.spi.IContaBancariaRepositorio;
import dev.sauloaraujo.d5.framework.dominio.spi.NaoAutenticadoExcecao;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.result.MockMvcResultMatchers;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest(
    properties = {
      "spring.datasource.url=${cesbank.test.datasource.url:jdbc:h2:mem:f008-contexto;DB_CLOSE_DELAY=-1}",
      "spring.datasource.username=${cesbank.test.datasource.username:sa}",
      "spring.datasource.password=${cesbank.test.datasource.password:}",
      "spring.jpa.hibernate.ddl-auto=create-drop",
      "cesbank.agendamentos.ativo=false"
    })
class FavoritoContextoTest {
  @Autowired WebApplicationContext contexto;

  @Autowired IContaBancariaRepositorio contas;

  @Autowired FavoritoServico dominio;
  @Autowired IFavoritoRepositorio repositorio;
  @Autowired FavoritoControlador controlador;

  @Test
  void registraComponentesSemSimularIntegracoes() {
    assertNotNull(repositorio);
    assertNotNull(controlador);
    assertThrows(NaoAutenticadoExcecao.class, () -> dominio.clienteAutenticado());
  }

  @Test
  @WithMockUser(username = "u", authorities = "USUARIO")
  void identidadeIntegradaUsaClienteDaSessao() {
    assertEquals("u", dominio.clienteAutenticado());
  }

  private MockMvc http() {
    return MockMvcBuilders.webAppContextSetup(contexto)
        .apply(SecurityMockMvcConfigurers.springSecurity())
        .build();
  }

  private MockHttpServletRequestBuilder pedido(String url, String corpo) {
    return MockMvcRequestBuilders.post(url)
        .contentType(MediaType.APPLICATION_JSON)
        .content(corpo)
        .with(
            SecurityMockMvcRequestPostProcessors.user("u")
                .authorities(new SimpleGrantedAuthority("USUARIO")))
        .with(SecurityMockMvcRequestPostProcessors.csrf());
  }

  private String campo(String json, String nome) {
    var padrao = Pattern.compile("\"" + nome + "\"\\s*:\\s*\"([^\"]+)\"").matcher(json);
    assertTrue(padrao.find(), json);
    return padrao.group(1);
  }

  @Test
  void permissoesPropriasDoMenuRespeitamPapelESessao() throws Exception {
    var mvc = http();
    for (var base :
        List.of(
            "agendamentos/agendamento",
            "favoritos/favorito",
            "documentacaobancaria/solicitacao-emissao")) {
      var url = "/backend/" + base + "/autorizacoes";
      mvc.perform(
              MockMvcRequestBuilders.get(url)
                  .with(
                      SecurityMockMvcRequestPostProcessors.user("u")
                          .authorities(new SimpleGrantedAuthority("USUARIO"))))
          .andExpect(MockMvcResultMatchers.status().isOk())
          .andExpect(MockMvcResultMatchers.jsonPath("$.buscar").value(true));
      mvc.perform(
              MockMvcRequestBuilders.get(url)
                  .with(
                      SecurityMockMvcRequestPostProcessors.user("outro")
                          .authorities(new SimpleGrantedAuthority("SEM_PERMISSAO"))))
          .andExpect(MockMvcResultMatchers.status().isOk())
          .andExpect(MockMvcResultMatchers.jsonPath("$.buscar").value(false));
      mvc.perform(MockMvcRequestBuilders.get(url))
          .andExpect(MockMvcResultMatchers.status().isUnauthorized());
    }
  }

  @Test
  void autenticacaoCentralPublicaAsTresPermissoesSemLiberarOutroPapel() throws Exception {
    var mvc = http();
    for (boolean permitido : List.of(true, false)) {
      var resposta =
          mvc.perform(
                  MockMvcRequestBuilders.get("/backend/autenticacao")
                      .with(
                          SecurityMockMvcRequestPostProcessors.user("u")
                              .authorities(
                                  new SimpleGrantedAuthority(
                                      permitido ? "USUARIO" : "SEM_PERMISSAO"))))
              .andExpect(MockMvcResultMatchers.status().isOk());

      for (var agregado : List.of("agendamento", "favorito", "solicitacaoEmissao"))
        resposta.andExpect(MockMvcResultMatchers.jsonPath("$." + agregado + ".buscar").value(permitido));
      resposta.andExpect(MockMvcResultMatchers.jsonPath("$.boleto.buscar").isBoolean());
    }

    mvc.perform(MockMvcRequestBuilders.get("/backend/autenticacao"))
        .andExpect(MockMvcResultMatchers.status().isUnauthorized());
  }

  private String cadastrar(MockMvc mvc, String numero, String documento) throws Exception {
    var corpo =
        """
        {"apelido":"Teste-%s","destino":{"tipo":"CONTA","instituicao":"12345678","agencia":"0001","conta":"%s","documento":"%s"}}
        """
            .formatted(UUID.randomUUID(), numero, documento);
    return campo(
        mvc.perform(pedido("/backend/favoritos/favorito/cadastrar", corpo))
            .andExpect(MockMvcResultMatchers.status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString(),
        "identificador");
  }

  @Test
  void httpIntegraFavoritoTransferenciaRealESegundaViaSemDuplicarDebito() throws Exception {
    var mvc = http();
    var origem = contas.buscarPorDadosBancarios(DadosBancarios.cesbank("0001", "1000000001"));
    var saldoAntes = origem.getSaldo();
    var contaId = origem.getIdentificador().orElseThrow().toString();
    var id = cadastrar(mvc, "3000000001", "11144477735");
    var base = "/backend/favoritos/favorito/" + id + "/transferencia";

    mvc.perform(pedido(base + "/previsualizar", "{\"contaOrigem\":\"" + contaId + "\"}"))
        .andExpect(MockMvcResultMatchers.status().isOk())
        .andExpect(MockMvcResultMatchers.jsonPath("$.invalido").value(false));
    var corpo =
        """
        {"idRequisicao":"%s","contaOrigem":"%s","valor":{"valor":"150.50","moeda":"BRL"},"confirmado":true,
         "destinoConfirmado":{"destino":{"tipo":"CONTA","instituicao":"12345678","agencia":"0001","conta":"3000000001","documento":"11144477735"},
         "identificadorDestino":"12345678:0001:3000000001","nomeTitular":null}}
        """
            .formatted(UUID.randomUUID(), contaId);
    var resposta =
        mvc.perform(pedido(base + "/confirmar", corpo))
            .andExpect(MockMvcResultMatchers.status().isOk())
            .andExpect(MockMvcResultMatchers.jsonPath("$.situacao").value("EFETIVADA"))
            .andReturn()
            .getResponse()
            .getContentAsString();
    var transacao = campo(resposta, "identificador");

    mvc.perform(pedido(base + "/confirmar", corpo))
        .andExpect(MockMvcResultMatchers.status().isOk())
        .andExpect(MockMvcResultMatchers.jsonPath("$.identificador").value(transacao));
    assertEquals(
        saldoAntes.subtrair(Dinheiro.reais("150.50")),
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
            .andExpect(MockMvcResultMatchers.status().isOk())
            .andExpect(MockMvcResultMatchers.jsonPath("$.situacao").value("GERADA"))
            .andReturn()
            .getResponse()
            .getContentAsString();
    var download =
        mvc.perform(
                MockMvcRequestBuilders.get(
                        "/backend/documentacaobancaria/solicitacao-emissao/"
                            + campo(documento, "identificador")
                            + "/arquivo")
                    .with(
                        SecurityMockMvcRequestPostProcessors.user("u")
                            .authorities(new SimpleGrantedAuthority("USUARIO"))))
            .andExpect(MockMvcResultMatchers.status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();
    var csv =
        new String(
            Base64.getDecoder().decode(campo(download, "conteudoBase64")), StandardCharsets.UTF_8);

    assertTrue(csv.contains("SEGUNDA VIA DE COMPROVANTE"));
    assertTrue(csv.contains(transacao));
    assertFalse(csv.contains("11144477735"));
    assertEquals(
        saldoAntes.subtrair(Dinheiro.reais("150.50")),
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
        .andExpect(MockMvcResultMatchers.status().isOk())
        .andExpect(MockMvcResultMatchers.jsonPath("$.invalido").value(true));
    mvc.perform(
            MockMvcRequestBuilders.get("/backend/favoritos/favorito/" + id + "/alteracao")
                .with(
                    SecurityMockMvcRequestPostProcessors.user("u")
                        .authorities(new SimpleGrantedAuthority("USUARIO"))))
        .andExpect(MockMvcResultMatchers.status().isOk())
        .andExpect(MockMvcResultMatchers.jsonPath("$.agregado.invalido").value(true));
  }
}
