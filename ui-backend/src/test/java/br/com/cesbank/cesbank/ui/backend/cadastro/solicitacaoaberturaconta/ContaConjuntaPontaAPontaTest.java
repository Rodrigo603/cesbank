package br.com.cesbank.cesbank.ui.backend.cadastro.solicitacaoaberturaconta;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.lancamentoconta.*;
import br.com.cesbank.cesbank.infraestrutura.cadastro.solicitacaoaberturaconta.ConsultaCepViaCep;
import java.math.BigDecimal;
import java.net.*;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.json.BasicJsonParser;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = {
      "spring.datasource.url=jdbc:h2:mem:conjuntas-f005;DB_CLOSE_DELAY=-1",
      "spring.datasource.username=sa",
      "spring.datasource.password=",
      "spring.jpa.hibernate.ddl-auto=create-drop",
      "cesbank.demonstracao.ativa=false",
      "cesbank.agendamentos.ativo=false"
    })
class ContaConjuntaPontaAPontaTest {
  @LocalServerPort int porta;
  @Autowired JdbcTemplate jdbc;
  @Autowired LancamentoContaServico lancamentos;
  @Autowired PlatformTransactionManager transacoes;
  @MockitoBean ConsultaCepViaCep cep;
  final BasicJsonParser json = new BasicJsonParser();
  final String base = "cadastro/solicitacao-abertura-conta/";
  final String conj = "cadastro/conta-conjunta/";
  final String decisao =
      "{\"documentosCompativeis\":true,\"restricoes\":[],\"justificativa\":\"Conferência documental"
          + " explícita no teste\"}";

  @Test
  void aberturaAceitesDebitoIsolamentoRollbackERepeticao() throws Exception {
    when(cep.consultar("01001000"))
        .thenReturn(new ConsultaCepViaCep.EnderecoCep("São Paulo", "SP", "3550308"));
    try (var ana = new Sessao();
        var bia = new Sessao();
        var admin = new Sessao();
        var terceiro = new Sessao()) {
      admin.login("a", "a", 200);
      admin.get("autenticacao", 200);
      var individual = abrir(bia, admin, "11144477735", "INDIVIDUAL", "bia.conjunta");
      bia.login("bia.conjunta", "Senha9Forte", 200);
      bia.get("autenticacao", 200);
      var pendente = abrir(ana, admin, "52998224725", "CONJUNTA_SIMPLES", "ana.conjunta");
      assertEquals("APROVADA", pendente.get("situacao"));
      assertEquals(
          0L,
          jdbc.queryForObject(
              "select count(*) from CBA_CONTA_BANCARIA where CBA_REFERENCIA_ABERTURA=?",
              Long.class,
              pendente.get("requisicao")));
      ana.login("ana.conjunta", "Senha9Forte", 200);
      ana.get("autenticacao", 200);
      terceiro.login("u", "u", 200);
      terceiro.get("autenticacao", 200);
      var id = pendente.get("identificador").toString();
      assertFalse(terceiro.get(conj + "pesquisa", 200).contains(id + "\""));
      terceiro.post(conj + id + "/aceitar", consentimento(), 403);
      assertTrue(bia.get(conj + "pesquisa", 200).contains("CONJUNTA_SIMPLES"));
      bia.post(conj + id + "/aceitar", consentimento(), 200);
      bia.post(conj + id + "/aceitar", consentimento(), 200);
      assertEquals(
          0L,
          jdbc.queryForObject(
              "select count(*) from CBA_CONTA_BANCARIA where CBA_REFERENCIA_ABERTURA=?",
              Long.class,
              pendente.get("requisicao")));
      var aceite1 =
          CompletableFuture.supplyAsync(() -> {
            try {
              return ana.post(conj + id + "/aceitar", consentimento(), 200);
            } catch (Exception e) {
              throw new CompletionException(e);
            }
          });
      var aceite2 =
          CompletableFuture.supplyAsync(() -> {
            try {
              return ana.post(conj + id + "/aceitar", consentimento(), 200);
            } catch (Exception e) {
              throw new CompletionException(e);
            }
          });
      var criada = json.parseMap(aceite1.get(15, TimeUnit.SECONDS));
      aceite2.get(15, TimeUnit.SECONDS);
      String conta = criada.get("conta").toString();
      ana.post(conj + id + "/aceitar", consentimento(), 200);
      assertEquals("CONTA_CONFIRMADA", criada.get("situacao"));
      assertEquals(
          2L,
          jdbc.queryForObject(
              "select count(*) from CTB_COTITULAR_BANCARIO where CBA_ID=?",
              Long.class,
              Long.valueOf(conta)));
      assertEquals(
          "CONJUNTA_SIMPLES",
          jdbc.queryForObject(
              "select CBA_SUBTIPO from CBA_CONTA_BANCARIA where CBA_ID=?",
              String.class,
              Long.valueOf(conta)));
      assertEquals(0, saldo(conta).signum());
      for (var sessao : List.of(ana, bia))
        assertTrue(
            sessao
                .get("operacoesbancarias/conta-bancaria/pesquisa", 200)
                .contains("\"identificador\":\"" + conta + "\""));
      assertFalse(
          terceiro
              .get("operacoesbancarias/conta-bancaria/pesquisa", 200)
              .contains("\"identificador\":\"" + conta + "\""));
      creditar(conta, "100.00");
      ana.get("operacoesbancarias/limites-conta/" + conta + "/visualizacao", 200);
      bia.get("operacoesbancarias/limites-conta/" + conta + "/visualizacao", 200);
      String destino = individual.get("conta").toString();
      var dados =
          jdbc.queryForMap(
              "select CBA_INSTITUICAO,CBA_AGENCIA,CBA_NUMERO from CBA_CONTA_BANCARIA where"
                  + " CBA_ID=?",
              Long.valueOf(destino));
      String pedido =
          "{\"idRequisicao\":\""
              + UUID.randomUUID()
              + "\",\"contaOrigem\":\""
              + conta
              + "\",\"destino\":{\"forma\":\"DADOS_BANCARIOS\",\"dadosBancarios\":{\"instituicao\":\""
              + dados.get("CBA_INSTITUICAO")
              + "\",\"agencia\":\""
              + dados.get("CBA_AGENCIA")
              + "\",\"numero\":\""
              + dados.get("CBA_NUMERO")
              + "\"}},\"valor\":{\"valor\":\"10.00\",\"moeda\":\"BRL\"},\"confirmado\":true}";
      String operacao = UUID.randomUUID().toString();
      String transferencia = "operacoesbancarias/transferencia/transferir";
      var erro = json.parseMap(ana.postOp(transferencia, pedido, operacao, 428));
      String aprovacao = erro.get("aprovacao").toString();
      assertEquals(new BigDecimal("100.00"), saldo(conta));
      assertEquals(0, saldo(destino).signum());
      terceiro.post(conj + "debito/" + aprovacao + "/aprovar", "{}", 403);
      ana.post(conj + "debito/" + aprovacao + "/aprovar", "{}", 200);
      ana.postOp(transferencia, pedido, operacao, 428);
      bia.post(conj + "debito/" + aprovacao + "/aprovar", "{}", 200);
      ana.postOp(transferencia, pedido.replace("10.00", "11.00"), operacao, 409);
      assertEquals(new BigDecimal("100.00"), saldo(conta));
      var efetuada = json.parseMap(ana.postOp(transferencia, pedido, operacao, 200));
      assertEquals("EFETIVADA", efetuada.get("situacao"));
      ana.postOp(transferencia, pedido, operacao, 200);
      assertEquals(new BigDecimal("90.00"), saldo(conta));
      assertEquals(new BigDecimal("10.00"), saldo(destino));
      assertTrue(
          bia.get("operacoesbancarias/transferencia/pesquisa", 200)
              .contains(efetuada.get("identificador").toString()));
      // Uma ordem automática usa referência estável e também aguarda todos; o aceite não é perdido
      // pelo rollback.
      var tx = new TransactionTemplate(transacoes);
      assertThrows(
          DebitoConjuntoPendenteExcecao.class,
          () -> tx.executeWithoutResult(t -> debitar(conta, "debito-automatico", "5.00")));
      String automatico =
          jdbc.queryForObject(
              "select ADC_ID from ADC_APROVACAO_DEBITO_CONJUNTO where ADC_REFERENCIA like"
                  + " '%debito-automatico%'",
              String.class);
      ana.post(conj + "debito/" + automatico + "/aprovar", "{}", 200);
      bia.post(conj + "debito/" + automatico + "/aprovar", "{}", 200);
      assertThrows(
          IllegalStateException.class,
          () ->
              tx.executeWithoutResult(t -> {
                debitar(conta, "debito-automatico", "5.00");
                throw new IllegalStateException("Rollback explícito");
              }));
      assertEquals(new BigDecimal("90.00"), saldo(conta));
      assertFalse(
          jdbc.queryForObject(
              "select ADC_CONSUMIDA from ADC_APROVACAO_DEBITO_CONJUNTO where ADC_ID=?",
              Boolean.class,
              automatico));
      var debito1 =
          CompletableFuture.runAsync(
              () -> tx.executeWithoutResult(t -> debitar(conta, "debito-automatico", "5.00")));
      var debito2 =
          CompletableFuture.runAsync(
              () -> tx.executeWithoutResult(t -> debitar(conta, "debito-automatico", "5.00")));
      debito1.get(15, TimeUnit.SECONDS);
      debito2.get(15, TimeUnit.SECONDS);
      assertEquals(new BigDecimal("85.00"), saldo(conta));
      // Conta solidária: os dois aceitam a abertura, mas qualquer um pode movimentar.
      try (var carla = new Sessao()) {
        var solidaria = abrir(carla, admin, "39053344705", "CONJUNTA_SOLIDARIA", "carla.conjunta");
        carla.login("carla.conjunta", "Senha9Forte", 200);
        carla.get("autenticacao", 200);
        String sid = solidaria.get("identificador").toString();
        carla.post(conj + sid + "/aceitar", consentimento(), 200);
        var pronta = json.parseMap(bia.post(conj + sid + "/aceitar", consentimento(), 200));
        String contaSolidaria = pronta.get("conta").toString();
        creditar(contaSolidaria, "50.00");
        var p2 =
            pedido
                .replace(conta + "\",\"destino", contaSolidaria + "\",\"destino")
                .replace(
                    pedido.substring(
                        pedido.indexOf("idRequisicao") + 15, pedido.indexOf("idRequisicao") + 51),
                    UUID.randomUUID().toString());
        bia.postOp(transferencia, p2, UUID.randomUUID().toString(), 200);
        assertEquals(new BigDecimal("40.00"), saldo(contaSolidaria));
      }
    }
  }

  void creditar(String conta, String valor) {
    new TransactionTemplate(transacoes)
        .executeWithoutResult(t ->
            lancamentos.movimentar(
                new ContaBancariaIdentificador(conta),
                NaturezaLancamento.CREDITO,
                Dinheiro.reais(valor),
                UUID.randomUUID().toString(),
                TipoLancamento.OUTROS,
                "Crédito explícito de teste",
                Instant.now()));
  }

  void debitar(String conta, String referencia, String valor) {
    lancamentos.movimentar(
        new ContaBancariaIdentificador(conta),
        NaturezaLancamento.DEBITO,
        Dinheiro.reais(valor),
        referencia,
        TipoLancamento.OUTROS,
        "Débito de teste",
        Instant.now());
  }

  String consentimento() {
    return "{\"aceitouTermos\":true,\"aceitouPrivacidade\":true,\"versaoTermos\":\"academica-2026.12.1\",\"versaoPrivacidade\":\"academica-2026.12.1\"}";
  }

  Map<String, Object> abrir(Sessao cliente, Sessao admin, String cpf, String subtipo, String login)
      throws Exception {
    cliente.get(base + "inclusao", 200);
    String corpo =
        envio(UUID.randomUUID().toString())
            .replace("52998224725", cpf)
            .replace("\"subtipoConta\":\"INDIVIDUAL\"", "\"subtipoConta\":\"" + subtipo + "\"");
    if (!subtipo.equals("INDIVIDUAL"))
      corpo =
          corpo.replace(
              "\"subtipoConta\":", "\"cpfsCotitulares\":[\"11144477735\"],\"subtipoConta\":");
    var entrada = json.parseMap(cliente.post(base + "incluir", corpo, 200));
    var revisada =
        json.parseMap(admin.post(base + entrada.get("identificador") + "/revisar", decisao, 200));
    cliente.post(
        base + entrada.get("requisicao") + "/ativar-acesso",
        "{\"login\":\"" + login + "\",\"senha\":\"Senha9Forte\"}",
        200);
    return revisada;
  }

  BigDecimal saldo(String conta) {
    return jdbc.queryForObject(
        "select CBA_SALDO from CBA_CONTA_BANCARIA where CBA_ID=?",
        BigDecimal.class,
        Long.valueOf(conta));
  }

  String envio(String req) {
    return """
    {"requisicao":"%s","cpf":"52998224725","nomeCivil":"Maria Silva","nomeSocial":"Lua","nascimento":"1990-01-01",
    "endereco":{"logradouro":"Praça da Sé","bairro":"Sé","municipio":"São Paulo","uf":"SP","cep":"01001000"},
    "contatos":[{"categoria":"TELEFONE","tipo":"MOVEL","ddd":"11","valor":"999998888","principal":true},{"categoria":"EMAIL","tipo":"EMAIL","ddd":"","valor":"maria@example.com","principal":true}],
    "qualificacao":{"ocupacao":"EMPREGADO","renda":{"valor":"5000.00","periodicidade":"MENSAL","referencia":"2026-12-01","descricao":null}},
    "documentos":[{"tipo":"RG","numero":"123","cpf":"52998224725","validade":"2035-01-01","nomeArquivo":"rg.txt","conteudoBase64":"ZG9jdW1lbnRv"}],
    "aceitouTermos":true,"aceitouPrivacidade":true,"versaoTermos":"academica-2026.12.1","versaoPrivacidade":"academica-2026.12.1",
    "tipoConta":"CONTA_DEPOSITO_A_VISTA","subtipoConta":"INDIVIDUAL"}
    """
        .formatted(req);
  }

  class Sessao implements AutoCloseable {
    final CookieManager cookies = new CookieManager(null, CookiePolicy.ACCEPT_ALL);
    final HttpClient http = HttpClient.newBuilder().cookieHandler(cookies).build();

    String get(String caminho, int esperado) throws Exception {
      return enviar(caminho, null, null, esperado);
    }

    String operacao = UUID.randomUUID().toString();

    String post(String caminho, String corpo, int esperado) throws Exception {
      return enviar(caminho, corpo, null, esperado);
    }

    String postOp(String caminho, String corpo, String token, int esperado) throws Exception {
      operacao = token;
      return post(caminho, corpo, esperado);
    }

    String login(String login, String senha, int esperado) throws Exception {
      return enviar(
          "autenticacao",
          null,
          "Basic "
              + Base64.getEncoder()
                  .encodeToString((login + ":" + senha).getBytes(StandardCharsets.UTF_8)),
          esperado);
    }

    String enviar(String caminho, String corpo, String auth, int esperado) throws Exception {
      var r =
          HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + porta + "/backend/" + caminho));
      if (auth != null) r.header("Authorization", auth);
      r.header("X-Operacao-Conjunta", operacao);
      if (corpo != null) {
        cookies.getCookieStore().getCookies().stream()
            .filter(c -> c.getName().equals("XSRF-TOKEN"))
            .findFirst()
            .ifPresent(c -> r.header("X-XSRF-TOKEN", c.getValue()));
        r.header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(corpo));
      }
      var resposta = http.send(r.build(), HttpResponse.BodyHandlers.ofString());
      assertEquals(esperado, resposta.statusCode(), caminho + " " + resposta.body());
      return resposta.body();
    }

    public void close() {
      http.close();
    }
  }
}
