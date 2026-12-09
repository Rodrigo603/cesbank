package br.com.cesbank.cesbank.ui.backend.cadastro.solicitacaoaberturaconta;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta.spi.*;
import java.math.BigDecimal;
import java.net.*;
import java.net.http.*;
import java.util.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/** HTTP e persistência reais em H2; somente CEP/documentos/restrições são fontes simuladas. */
@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = {
      "spring.datasource.url=jdbc:h2:mem:abertura-i2-http;DB_CLOSE_DELAY=-1",
      "spring.datasource.username=sa",
      "spring.datasource.password=",
      "spring.jpa.hibernate.ddl-auto=create-drop",
      "cesbank.demonstracao.ativa=false",
      "cesbank.agendamentos.ativo=false"
    })
class AberturaContaIntegracaoHttpTest {
  @LocalServerPort int porta;
  @Autowired JdbcTemplate jdbc;
  @MockitoBean IReferenciasCadastrais referencias;
  @MockitoBean IValidacaoCadastral validacao;

  @org.springframework.test.context.bean.override.mockito.MockitoSpyBean
  br.com.cesbank.cesbank.aplicacao.cadastro.solicitacaoaberturaconta.spi.IAberturaContaIntegracao
      abertura;

  @BeforeEach
  void prepararFontesDeTeste() {
    when(referencias.vigentes())
        .thenReturn(
            new IReferenciasCadastrais.Referencias(
                Set.of("RG"),
                Set.of(new IReferenciasCadastrais.Ocupacao("EMPREGADO", "Empregado")),
                "1",
                "1"));
    when(referencias.codigoIbgePara(anyString(), anyString(), anyString())).thenReturn("3550308");
    when(referencias.enderecoCompativel(any())).thenReturn(true);
    when(referencias.limitesPara(any()))
        .thenReturn(
            new IReferenciasCadastrais.LimitesIniciais(
                new BigDecimal("1000.00"),
                new BigDecimal("200.00"),
                new BigDecimal("500.00"),
                new BigDecimal("300.00")));
    when(validacao.documentoCompativel(any(), any())).thenReturn(true);
    when(validacao.restricoes(any())).thenReturn(List.of());
  }

  @Test
  void novoClienteAbreContaUmaVezSemSessaoComLimitesPersistidos() throws Exception {
    var cookies = new CookieManager(null, CookiePolicy.ACCEPT_ALL);
    try (var http = HttpClient.newBuilder().cookieHandler(cookies).build()) {
      assertEquals(200, get(http, "cadastro/solicitacao-abertura-conta/inclusao").statusCode());
      assertEquals(401, get(http, "credito/contrato-emprestimo/pesquisa").statusCode());
      String corpo = envio("52998224725", "INDIVIDUAL");
      assertEquals(403, post(http, corpo, "").statusCode());
      var resposta = post(http, corpo, token(cookies));
      assertEquals(200, resposta.statusCode(), resposta.body());
      assertTrue(resposta.body().contains("CONTA_CONFIRMADA"), resposta.body());
      var repetida = post(http, corpo, token(cookies));
      assertEquals(200, repetida.statusCode(), repetida.body());
      assertEquals(resposta.body(), repetida.body());
      assertEquals(
          1L,
          jdbc.queryForObject(
              "select count(*) from CLI_CLIENTE where CLI_CPF='52998224725'", Long.class));
      var conta =
          jdbc.queryForMap(
              "select CBA_SALDO, CBA_CLIENTE from CBA_CONTA_BANCARIA where"
                  + " CBA_TITULAR_DOCUMENTO='52998224725'");
      assertEquals(0, ((BigDecimal) conta.get("CBA_SALDO")).compareTo(BigDecimal.ZERO));
      assertNotNull(conta.get("CBA_CLIENTE"));
      assertEquals(
          1L,
          jdbc.queryForObject(
              "select count(*) from SAC_SOLICITACAO where SAC_CPF='52998224725'", Long.class));
      var limites =
          jdbc.queryForMap(
              "select LMC_DIARIO, LMC_POR_TRANSACAO, LMC_NOTURNO, LMC_SAQUE from"
                  + " LMC_LIMITES_CONTA");
      assertEquals(new BigDecimal("1000.00"), limites.get("LMC_DIARIO"));
      assertEquals(new BigDecimal("500.00"), limites.get("LMC_POR_TRANSACAO"));
      assertEquals(new BigDecimal("200.00"), limites.get("LMC_NOTURNO"));
      assertEquals(new BigDecimal("300.00"), limites.get("LMC_SAQUE"));
    }
  }

  @Test
  void falhaOperacionalDesfazSolicitacaoClienteContaELimites() throws Exception {
    // Conjuntas agora são suportadas. Induz a falha operacional real sem usar a antiga
    // indisponibilidade como fixture.
    doThrow(new IllegalStateException("Integração pendente: falha operacional induzida no teste"))
        .when(abertura)
        .abrir(any());
    var cookies = new CookieManager(null, CookiePolicy.ACCEPT_ALL);
    try (var http = HttpClient.newBuilder().cookieHandler(cookies).build()) {
      get(http, "cadastro/solicitacao-abertura-conta/inclusao");
      var resposta = post(http, envio("11144477735", "INDIVIDUAL"), token(cookies));
      assertEquals(503, resposta.statusCode(), resposta.body());
      assertEquals(
          0L,
          jdbc.queryForObject(
              "select count(*) from CLI_CLIENTE where CLI_CPF='11144477735'", Long.class));
      assertEquals(
          0L,
          jdbc.queryForObject(
              "select count(*) from SAC_SOLICITACAO where SAC_CPF='11144477735'", Long.class));
      assertEquals(
          0L,
          jdbc.queryForObject(
              "select count(*) from CBA_CONTA_BANCARIA where CBA_TITULAR_DOCUMENTO='11144477735'",
              Long.class));
    }
  }

  private HttpResponse<String> get(HttpClient http, String caminho) throws Exception {
    return http.send(
        HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + porta + "/backend/" + caminho))
            .GET()
            .build(),
        HttpResponse.BodyHandlers.ofString());
  }

  private HttpResponse<String> post(HttpClient http, String corpo, String token) throws Exception {
    return http.send(
        HttpRequest.newBuilder(
                URI.create(
                    "http://127.0.0.1:"
                        + porta
                        + "/backend/cadastro/solicitacao-abertura-conta/incluir"))
            .header("Content-Type", "application/json")
            .header("X-XSRF-TOKEN", token)
            .POST(HttpRequest.BodyPublishers.ofString(corpo))
            .build(),
        HttpResponse.BodyHandlers.ofString());
  }

  private String token(CookieManager cookies) {
    return cookies.getCookieStore().getCookies().stream()
        .filter(c -> c.getName().equals("XSRF-TOKEN"))
        .map(HttpCookie::getValue)
        .findFirst()
        .orElseThrow();
  }

  private String envio(String cpf, String subtipo) {
    return """
    {"requisicao":"%s","cpf":"%s","nomeCivil":"Maria Silva","nomeSocial":"Lua",
    "nascimento":"1990-01-01","endereco":{"logradouro":"Praça da Sé","bairro":"Sé","municipio":"São Paulo","uf":"SP","cep":"01001000"},
    "contatos":[{"categoria":"TELEFONE","tipo":"MOVEL","ddd":"11","valor":"999998888","principal":true},{"categoria":"EMAIL","tipo":"EMAIL","ddd":"","valor":"maria@example.com","principal":true}],
    "qualificacao":{"ocupacao":"EMPREGADO","renda":{"valor":"1500.00","periodicidade":"MENSAL","referencia":"2026-12-01","descricao":null}},
    "documentos":[{"tipo":"RG","numero":"123","cpf":"%s","validade":"2035-01-01","nomeArquivo":"rg.txt","conteudoBase64":"ZG9jdW1lbnRv"}],
    "aceitouTermos":true,"aceitouPrivacidade":true,"versaoTermos":"1","versaoPrivacidade":"1",
    "tipoConta":"CONTA_DEPOSITO_A_VISTA","subtipoConta":"%s"}
    """
        .formatted(UUID.randomUUID(), cpf, cpf, subtipo);
  }
}
