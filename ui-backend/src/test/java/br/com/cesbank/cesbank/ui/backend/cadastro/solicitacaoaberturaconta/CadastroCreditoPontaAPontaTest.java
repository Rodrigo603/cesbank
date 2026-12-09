package br.com.cesbank.cesbank.ui.backend.cadastro.solicitacaoaberturaconta;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import br.com.cesbank.cesbank.aplicacao.credito.contratoemprestimo.spi.IOperacoesContaIntegracao;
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
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Servidor HTTP, segurança, fontes internas e banco reais; somente a geografia externa é simulada.
 */
@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = {
      "spring.datasource.url=jdbc:h2:mem:cadastro-credito-i2;DB_CLOSE_DELAY=-1",
      "spring.datasource.username=sa",
      "spring.datasource.password=",
      "spring.jpa.hibernate.ddl-auto=create-drop",
      "cesbank.demonstracao.ativa=false",
      "cesbank.agendamentos.ativo=false"
    })
class CadastroCreditoPontaAPontaTest {
  @LocalServerPort int porta;
  @Autowired JdbcTemplate jdbc;
  @Autowired LancamentoContaServico lancamentos;
  @Autowired PlatformTransactionManager transacoes;

  @Autowired
  br.com.cesbank.cesbank.dominio.credito.contratoemprestimo.spi.IContratoEmprestimoRepositorio
      contratos;

  @MockitoBean ConsultaCepViaCep cep;
  @MockitoSpyBean IOperacoesContaIntegracao operacoes;
  final BasicJsonParser json = new BasicJsonParser();

  @Test
  void revisaoAcessoContaCreditoEQuitacaoUsamOsMesmosRegistros() throws Exception {
    when(cep.consultar("01001000"))
        .thenReturn(new ConsultaCepViaCep.EnderecoCep("São Paulo", "SP", "3550308"));
    try (var cliente = new Sessao();
        var admin = new Sessao();
        var terceiro = new Sessao()) {
      cliente.get("cadastro/solicitacao-abertura-conta/inclusao", 200);
      String requisicao = UUID.randomUUID().toString();
      var abertura =
          json.parseMap(
              cliente.post("cadastro/solicitacao-abertura-conta/incluir", envio(requisicao), 200));
      assertEquals("EM_ANALISE", abertura.get("situacao"));
      String id = abertura.get("identificador").toString();
      assertEquals(0L, jdbc.queryForObject("select count(*) from CLI_CLIENTE", Long.class));
      terceiro.get("cadastro/solicitacao-abertura-conta/" + requisicao + "/acompanhamento", 403);
      cliente.post(
          "cadastro/solicitacao-abertura-conta/" + requisicao + "/ativar-acesso",
          "{\"login\":\"cliente.teste\",\"senha\":\"Senha9Forte\"}",
          409);
      terceiro.login("u", "u", 200);
      terceiro.get("cadastro/solicitacao-abertura-conta/revisao", 403);
      admin.login("a", "a", 200);
      assertTrue(admin.get("cadastro/solicitacao-abertura-conta/revisao", 200).contains("rg.txt"));
      admin.get("autenticacao", 200); // Renova o token após login.
      var revisao =
          json.parseMap(
              admin.post(
                  "cadastro/solicitacao-abertura-conta/" + id + "/revisar",
                  "{\"documentosCompativeis\":true,\"restricoes\":[],\"justificativa\":\"Anexos e"
                      + " cadastro conferidos pelo administrador no cenário de teste\"}",
                  200));
      assertEquals("CONTA_CONFIRMADA", revisao.get("situacao"));
      String conta = revisao.get("conta").toString();
      cliente.get("cadastro/solicitacao-abertura-conta/" + requisicao + "/acompanhamento", 200);
      cliente.post(
          "cadastro/solicitacao-abertura-conta/" + requisicao + "/ativar-acesso",
          "{\"login\":\"cliente.teste\",\"senha\":\"Senha9Forte\"}",
          200);
      cliente.login("cliente.teste", "Senha9Forte", 200);
      String contas = cliente.get("operacoesbancarias/conta-bancaria/pesquisa", 200);
      assertTrue(contas.contains("\"identificador\":\"" + conta + "\""), contas);
      assertTrue(
          terceiro.get("operacoesbancarias/conta-bancaria/pesquisa", 200).contains("\"total\":0"));
      assertFalse(
          jdbc.queryForObject("select DCL_SENHA_RESUMO from DCL_DADOS_CLIENTE", String.class)
              .contains("Senha9Forte"));
      // Movimentação de teste explícita: três meses completos, via serviço financeiro real.
      var agora = Instant.now();
      var mes = LocalDate.now(ZoneId.of("America/Sao_Paulo")).withDayOfMonth(1);
      new TransactionTemplate(transacoes)
          .executeWithoutResult(t -> {
            for (int i = 1; i <= 3; i++)
              lancamentos.movimentar(
                  new ContaBancariaIdentificador(conta),
                  NaturezaLancamento.CREDITO,
                  Dinheiro.reais("5000.00"),
                  "renda-teste:" + i,
                  TipoLancamento.OUTROS,
                  "Renda de teste",
                  mes.minusMonths(i).atStartOfDay(ZoneId.of("America/Sao_Paulo")).toInstant());
          });
      cliente.get("autenticacao", 200);
      var proposta =
          json.parseMap(
              cliente.post(
                  "credito/proposta-credito/simular",
                  "{\"valor\":\"1000.00\",\"meses\":12,\"primeiroVencimento\":\""
                      + mes.withDayOfMonth(
                              LocalDate.now(ZoneId.of("America/Sao_Paulo")).getDayOfMonth())
                          .plusDays(31)
                      + "\"}",
                  200));
      String propostaId = proposta.get("identificador").toString();
      cliente.post("credito/proposta-credito/" + propostaId + "/analisar", "", 200);
      terceiro.get("credito/proposta-credito/" + propostaId + "/visualizacao", 403);
      BigDecimal antes = saldo(conta);
      var contrato =
          json.parseMap(
              cliente.post(
                  "credito/proposta-credito/" + propostaId + "/contratar",
                  "{\"conta\":\"" + conta + "\",\"valorAceito\":\"1000.00\"}",
                  200));
      assertEquals("ATIVO", contrato.get("situacao"));
      String contratoId = contrato.get("identificador").toString();
      BigDecimal liberado = saldo(conta).subtract(antes);
      assertTrue(liberado.signum() > 0 && liberado.compareTo(new BigDecimal("1000.00")) < 0);
      cliente.post(
          "credito/proposta-credito/" + propostaId + "/contratar",
          "{\"conta\":\"" + conta + "\",\"valorAceito\":\"1000.00\"}",
          200);
      assertEquals(0, saldo(conta).compareTo(antes.add(liberado)));
      String comando = UUID.randomUUID().toString();
      var q =
          json.parseMap(
              cliente.post(
                  "credito/contrato-emprestimo/" + contratoId + "/simular-quitacao",
                  "{\"modalidade\":\"TOTAL\",\"valor\":\"0.00\",\"comando\":\"" + comando + "\"}",
                  200));
      String quitar =
          "{\"modalidade\":\"TOTAL\",\"valor\":\"0.00\",\"comando\":\""
              + comando
              + "\",\"valorEsperado\":\""
              + q.get("valorPagar")
              + "\"}";
      assertTrue(
          cliente
              .post("credito/contrato-emprestimo/" + contratoId + "/quitar", quitar, 200)
              .contains("LIQUIDADO"));
      var apos = saldo(conta);
      cliente.post("credito/contrato-emprestimo/" + contratoId + "/quitar", quitar, 200);
      assertEquals(0, saldo(conta).compareTo(apos));
      assertEquals(
          1L,
          jdbc.queryForObject(
              "select count(*) from RCA_REVISAO_CADASTRO where RCA_CPF='52998224725'", Long.class));
      assertEquals(1L, jdbc.queryForObject("select count(*) from ACS_ACESSO_CADASTRO", Long.class));
      assertEquals(1L, jdbc.queryForObject("select count(*) from CEM_CONTRATO", Long.class));
      terceiro.get("identidadeacesso/dados-cliente/cliente.teste", 403);
      cliente.post(
          "identidadeacesso/dados-cliente/me/senha",
          "{\"senhaAtual\":\"Senha9Forte\",\"novaSenha\":\"Outra8Segura\",\"canal\":\"WEB\"}",
          200);
      try (var novaSessao = new Sessao()) {
        novaSessao.login("cliente.teste", "Senha9Forte", 401);
        novaSessao.login("cliente.teste", "Outra8Segura", 200);
      }
      // Cancelamento concorrente não pode ultrapassar uma liberação já em andamento.
      var p2 =
          json.parseMap(
              cliente.post(
                  "credito/proposta-credito/simular",
                  "{\"valor\":\"100.00\",\"meses\":3,\"primeiroVencimento\":\""
                      + LocalDate.now(ZoneId.of("America/Sao_Paulo")).plusDays(31)
                      + "\"}",
                  200));
      String pid = p2.get("identificador").toString();
      var analisada =
          json.parseMap(cliente.post("credito/proposta-credito/" + pid + "/analisar", "", 200));
      String cid = analisada.get("contratoAssociado").toString();
      var iniciouCredito = new CountDownLatch(1);
      var liberarCredito = new CountDownLatch(1);
      doAnswer(
              chamada -> {
                iniciouCredito.countDown();
                assertTrue(liberarCredito.await(10, TimeUnit.SECONDS));
                return chamada.callRealMethod();
              })
          .when(operacoes)
          .creditar(eq(conta), any(BigDecimal.class), eq("emprestimo:" + pid));
      var contratacao =
          CompletableFuture.supplyAsync(() -> {
            try {
              return cliente.post(
                  "credito/proposta-credito/" + pid + "/contratar",
                  "{\"conta\":\"" + conta + "\",\"valorAceito\":\"100.00\"}",
                  200);
            } catch (Exception e) {
              throw new CompletionException(e);
            }
          });
      assertTrue(iniciouCredito.await(5, TimeUnit.SECONDS));
      var cancelamento =
          CompletableFuture.supplyAsync(() -> {
            try {
              return cliente.post(
                  "credito/contrato-emprestimo/" + cid + "/cancelar",
                  "{\"motivo\":\"Cancelamento concorrente\"}",
                  409);
            } catch (Exception e) {
              throw new CompletionException(e);
            }
          });
      try {
        assertThrows(TimeoutException.class, () -> cancelamento.get(300, TimeUnit.MILLISECONDS));
      } finally {
        liberarCredito.countDown();
      }
      assertTrue(contratacao.get(10, TimeUnit.SECONDS).contains("ATIVO"));
      cancelamento.get(10, TimeUnit.SECONDS);
      // Cobrança com banco e adaptador reais: vencimento, repetição, falta de saldo e recuperação.
      var primeiro = LocalDate.now(ZoneId.of("America/Sao_Paulo")).plusDays(31);
      var cobranca =
          new br.com.cesbank.cesbank.aplicacao.credito.contratoemprestimo.CobrancaParcelasServico(
              contratos, operacoes);
      var transacao = new TransactionTemplate(transacoes);
      BigDecimal antesParcela = saldo(conta);
      transacao.executeWithoutResult(t -> {
        assertEquals(
            1,
            cobranca.processar(primeiro.atStartOfDay(ZoneId.of("America/Sao_Paulo")).toInstant()));
        assertEquals(
            0,
            cobranca.processar(primeiro.atStartOfDay(ZoneId.of("America/Sao_Paulo")).toInstant()));
      });
      assertTrue(saldo(conta).compareTo(antesParcela) < 0);
      transacao.executeWithoutResult(t ->
          lancamentos.movimentar(
              new ContaBancariaIdentificador(conta),
              NaturezaLancamento.DEBITO,
              new Dinheiro(saldo(conta), "BRL"),
              "retirada-teste",
              TipoLancamento.OUTROS,
              "Fixture de saldo insuficiente",
              agora));
      transacao.executeWithoutResult(t ->
          assertEquals(
              1,
              cobranca.processar(
                  primeiro
                      .plusMonths(1)
                      .atStartOfDay(ZoneId.of("America/Sao_Paulo"))
                      .toInstant())));
      assertEquals(
          "EM_ATRASO",
          jdbc.queryForObject(
              "select CEM_SITUACAO from CEM_CONTRATO where CEM_ID=?",
              String.class,
              Long.valueOf(cid)));
      assertEquals(0, saldo(conta).signum());
      transacao.executeWithoutResult(t -> {
        lancamentos.movimentar(
            new ContaBancariaIdentificador(conta),
            NaturezaLancamento.CREDITO,
            Dinheiro.reais("100.00"),
            "reposicao-teste",
            TipoLancamento.OUTROS,
            "Fixture de recuperação",
            agora);
        assertEquals(
            1,
            cobranca.processar(
                primeiro
                    .plusMonths(1)
                    .plusDays(3)
                    .atStartOfDay(ZoneId.of("America/Sao_Paulo"))
                    .toInstant()));
      });
      var aposCobranca = saldo(conta);
      assertTrue(aposCobranca.signum() > 0);
      assertEquals(
          "ATIVO",
          jdbc.queryForObject(
              "select CEM_SITUACAO from CEM_CONTRATO where CEM_ID=?",
              String.class,
              Long.valueOf(cid)));
      assertTrue(
          aposCobranca.compareTo(new BigDecimal("66.00"))
              < 0); // Principal/juros mais encargos do atraso.
      transacao.executeWithoutResult(t ->
          assertEquals(
              0,
              cobranca.processar(
                  primeiro
                      .plusMonths(1)
                      .plusDays(3)
                      .atStartOfDay(ZoneId.of("America/Sao_Paulo"))
                      .toInstant())));
      assertEquals(0, saldo(conta).compareTo(aposCobranca));
    }
  }

  @Test
  void revisaoIncompativelRecusaSemCriarClienteEImpedeReabertura() throws Exception {
    when(cep.consultar("01001000"))
        .thenReturn(new ConsultaCepViaCep.EnderecoCep("São Paulo", "SP", "3550308"));
    try (var solicitante = new Sessao();
        var admin = new Sessao()) {
      solicitante.get("cadastro/solicitacao-abertura-conta/inclusao", 200);
      var pendente =
          json.parseMap(
              solicitante.post(
                  "cadastro/solicitacao-abertura-conta/incluir",
                  envio(UUID.randomUUID().toString()).replace("52998224725", "11144477735"),
                  200));
      admin.login("a", "a", 200);
      admin.get("autenticacao", 200);
      String caminho =
          "cadastro/solicitacao-abertura-conta/" + pendente.get("identificador") + "/revisar";
      String decisao =
          "{\"documentosCompativeis\":false,\"restricoes\":[\"Pendência cadastral"
              + " registrada\"],\"justificativa\":\"Anexo incompatível na conferência do"
              + " cenário\"}";
      assertTrue(admin.post(caminho, decisao, 200).contains("RECUSADA"));
      admin.post(caminho, decisao, 409);
      assertEquals(
          0L,
          jdbc.queryForObject(
              "select count(*) from CLI_CLIENTE where CLI_CPF='11144477735'", Long.class));
      solicitante.post(
          "cadastro/solicitacao-abertura-conta/" + pendente.get("requisicao") + "/ativar-acesso",
          "{\"login\":\"recusado.teste\",\"senha\":\"Senha9Forte\"}",
          409);
    }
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

    String post(String caminho, String corpo, int esperado) throws Exception {
      return enviar(caminho, corpo, null, esperado);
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
