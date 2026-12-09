package br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import br.com.cesbank.cesbank.dominio.cadastro.cliente.*;
import br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta.spi.*;
import dev.sauloaraujo.d5.framework.dominio.spi.ISegurancaServico;
import io.cucumber.java.pt.*;
import java.math.*;
import java.time.*;
import java.util.*;

public class SolicitacaoAberturaContaStepDefinitions {
  private String dado = "";
  private SolicitacaoAberturaConta solicitacao;
  private RuntimeException erro;
  private Cliente cliente;
  private final IReferenciasCadastrais refs = mock(IReferenciasCadastrais.class);
  private final IValidacaoCadastral validacao = mock(IValidacaoCadastral.class);

  @Entao("a validação do anexo usa o CPF cadastral {string}")
  public void verificarCpfDoAnexo(String cpf) {
    assertEquals(cpf, cliente.getCpf().toString());
    var documento = solicitacao.getDocumentos().getFirst();
    assertEquals(cpf, documento.cpf());
    assertFalse(documento.conteudoBase64().isEmpty());
    verify(validacao).documentoCompativel(documento, cliente.getCpf());
  }

  void preparar(String texto) {
    dado = texto;
    when(refs.vigentes())
        .thenReturn(
            new IReferenciasCadastrais.Referencias(
                Set.of("RG"),
                Set.of(new IReferenciasCadastrais.Ocupacao("123", "Analista de sistemas")),
                "2026.1",
                "2026.1"));
    when(refs.enderecoCompativel(any())).thenReturn(true);
    when(validacao.documentoCompativel(any(), any())).thenReturn(true);
    when(validacao.restricoes(any())).thenReturn(List.of());
    if (texto.contains("endereço incompatível"))
      when(refs.enderecoCompativel(any())).thenReturn(false);
    if (texto.contains("verificador"))
      when(validacao.documentoCompativel(any(), any())).thenReturn(false);
    if (texto.contains("restrição cadastral"))
      when(validacao.restricoes(any())).thenReturn(List.of("Restrição"));
  }

  void executar(String texto) {
    try {
      var contatos = new ArrayList<>(SolicitacaoAberturaContaTest.contatos());
      if (dado.contains("dois telefones"))
        contatos.add(new Contato("TELEFONE", "FIXO", "81", "33334444", true));
      cliente =
          SolicitacaoAberturaContaTest.cliente(
              dado.contains("2008-11-30") ? LocalDate.of(2008, 11, 30) : LocalDate.of(1990, 1, 1),
              dado.contains("Lua Silva") ? Optional.of("Lua Silva") : Optional.empty(),
              contatos);
      if (dado.contains("12345678900")) new Cpf("12345678900");
      if (dado.contains("999"))
        cliente =
            new Cliente(
                Optional.empty(),
                cliente.getCpf(),
                cliente.getNomeCivil(),
                cliente.getNomeSocial(),
                cliente.getNascimento(),
                cliente.getDataCadastro(),
                cliente.getEndereco(),
                cliente.getContatos(),
                new QualificacaoCliente("999", cliente.getQualificacao().renda()));
      var original = SolicitacaoAberturaContaTest.solicitacao();
      solicitacao =
          new SolicitacaoAberturaConta(
              Optional.empty(),
              original.getRequisicao(),
              cliente,
              List.of(
                  SolicitacaoAberturaContaTest.documento(
                      dado.contains("2026-11-28")
                          ? LocalDate.of(2026, 11, 28)
                          : LocalDate.of(2030, 1, 1))),
              new AceiteTermos(
                  dado.contains("2025.1") ? "2025.1" : "2026.1",
                  "2026.1",
                  SolicitacaoAberturaContaTest.AGORA,
                  "web"),
              original.getTipoConta(),
              original.getSubtipoConta(),
              SituacaoSolicitacao.EM_ANALISE,
              Optional.empty(),
              Optional.empty());
      if (texto.contains("analisado") || texto.contains("aprovado"))
        new SolicitacaoAberturaContaServico(
                mock(ISegurancaServico.class), mock(ISolicitacaoAberturaContaRepositorio.class))
            .analisar(
                solicitacao,
                refs,
                validacao,
                dado.contains("já existe cliente"),
                SolicitacaoAberturaContaTest.AGORA);
      if (texto.contains("reenviado"))
        solicitacao.decidir(
            new DecisaoCadastro(true, "Reenvio", "todos", SolicitacaoAberturaContaTest.AGORA));
    } catch (RuntimeException e) {
      erro = e;
    }
  }

  void verificar(String texto) {
    if (texto.equals("o CPF é rejeitado")
        || texto.equals("a idade é rejeitada")
        || texto.equals("os contatos são rejeitados")) {
      assertInstanceOf(IllegalArgumentException.class, erro);
      return;
    }
    if (texto.startsWith("o nome exibido")) {
      assertEquals("Lua Silva", cliente.nomeExibido());
      assertEquals("Maria Silva", cliente.getNomeCivil());
      return;
    }
    if (texto.startsWith("o cadastro é recusado por")) {
      assertNull(erro);
      assertEquals(SituacaoSolicitacao.RECUSADA, solicitacao.getSituacao());
      assertEquals(
          texto.substring(texto.indexOf('"') + 1, texto.lastIndexOf('"')),
          solicitacao.getDecisao().orElseThrow().motivo());
      return;
    }
    if (texto.startsWith("a solicitação permanece")) {
      assertInstanceOf(IllegalStateException.class, erro);
      assertEquals(SituacaoSolicitacao.RECUSADA, solicitacao.getSituacao());
      return;
    }
    assertNull(erro);
    assertEquals(SituacaoSolicitacao.APROVADA, solicitacao.getSituacao());
    if (texto.startsWith("a solicitação aprovada")) {
      assertEquals("2e3ee20c-24d9-4000-8000-a2b6dd85cc1d", solicitacao.getRequisicao());
      assertTrue(solicitacao.getContaCriada().isEmpty());
    } else
      assertEquals(
          new BigDecimal("3000.00"), solicitacao.criarCliente().getQualificacao().renda().valor());
  }

  @Dado(
      "^(o\\ CPF\\ informado\\ é\\ \"12345678900\"|já\\ existe\\ cliente\\ com\\ CPF\\"
          + " \"52998224725\"|o\\ nascimento\\ informado\\ é\\ \"2008\\-11\\-30\"|o\\ nome\\"
          + " civil\\ é\\ \"Maria\\ Silva\"\\ e\\ o\\ social\\ é\\ \"Lua\\ Silva\"|o\\ serviço\\"
          + " de\\ referências\\ informa\\ endereço\\ incompatível|os\\ dois\\ telefones\\ estão\\"
          + " marcados\\ como\\ principais|o\\ documento\\ vence\\ em\\ \"2026\\-11\\-28\"|o\\"
          + " verificador\\ informa\\ documento\\ incompatível\\ com\\ o\\ CPF|a\\ ocupação\\"
          + " \"999\"\\ não\\ pertence\\ à\\ tabela\\ vigente|o\\ aceite\\ usa\\ a\\ versão\\"
          + " \"2025\\.1\"\\ em\\ vez\\ de\\ \"2026\\.1\"|há\\ restrição\\ cadastral\\ para\\ o\\"
          + " CPF|todos\\ os\\ dados\\ foram\\ validados\\ pelos\\ provedores|a\\ qualificação\\"
          + " tem\\ renda\\ mensal\\ de\\ \"3000\\.00\")$")
  public void prepararPasso(String texto) {
    preparar(texto);
  }

  @Quando(
      "^(o\\ cadastro\\ é\\ validado|o\\ cadastro\\ é\\ analisado|o\\ cadastro\\ é\\ validado\\"
          + " em\\ \"2026\\-11\\-29\"|o\\ cadastro\\ é\\ analisado\\ e\\ reenviado|o\\ cadastro\\"
          + " é\\ aprovado)$")
  public void executarPasso(String texto) {
    executar(texto);
  }

  @Entao(
      "^(o\\ CPF\\ é\\ rejeitado|o\\ cadastro\\ é\\ recusado\\ por\\ \"CPF\\ já\\ cadastrado\"|a\\"
          + " idade\\ é\\ rejeitada|o\\ nome\\ exibido\\ é\\ \"Lua\\ Silva\"\\ e\\ o\\ civil\\"
          + " permanece\\ \"Maria\\ Silva\"|o\\ cadastro\\ é\\ recusado\\ por\\ \"Endereço\\"
          + " incompatível\"|os\\ contatos\\ são\\ rejeitados|o\\ cadastro\\ é\\ recusado\\ por\\"
          + " \"Documento\\ vencido\"|o\\ cadastro\\ é\\ recusado\\ por\\ \"Documento\\"
          + " incompatível\"|o\\ cadastro\\ é\\ recusado\\ por\\ \"Ocupação\\ inválida\"|o\\"
          + " cadastro\\ é\\ recusado\\ por\\ \"Consentimento\\ desatualizado\"|a\\ solicitação\\"
          + " permanece\\ recusada\\ e\\ exige\\ nova\\ solicitação|a\\ solicitação\\ aprovada\\"
          + " aguarda\\ a\\ confirmação\\ da\\ criação\\ de\\ conta|a\\ solicitação\\ preserva\\"
          + " a\\ qualificação\\ para\\ definir\\ limites\\ iniciais)$")
  public void verificarPasso(String texto) {
    verificar(texto);
  }

  @Dado("uma solicitação conjunta aprovada com dois titulares")
  public void conjuntaAprovada() {
    // Reutiliza a construção de dados válidos do cenário de abertura.
    var c = clienteValidoConjunta();
    solicitacao =
        new SolicitacaoAberturaConta(
            Optional.empty(),
            UUID.randomUUID().toString(),
            c,
            List.of(),
            new AceiteTermos("1", "1", Instant.parse("2026-12-09T12:00:00Z"), "teste"),
            TipoContaSolicitada.CONTA_DEPOSITO_A_VISTA,
            SubtipoContaSolicitada.CONJUNTA_SOLIDARIA,
            SituacaoSolicitacao.APROVADA,
            Optional.of(
                new DecisaoCadastro(
                    true, "Aprovado", "cadastro", Instant.parse("2026-12-09T12:00:00Z"))),
            Optional.empty(),
            List.of("11144477735"),
            List.of());
  }

  private Cliente clienteValidoConjunta() {
    return new Cliente(
        Optional.empty(),
        new Cpf("52998224725"),
        "Maria",
        Optional.empty(),
        LocalDate.of(1990, 1, 1),
        LocalDate.of(2026, 12, 9),
        new Endereco("Rua A", "Centro", "São Paulo", "SP", "01001000", "3550308"),
        List.of(
            new Contato("TELEFONE", "MOVEL", "11", "999999999", true),
            new Contato("EMAIL", "EMAIL", "", "maria@exemplo.com", true)),
        new QualificacaoCliente(
            "1",
            new RendaInformada(
                new BigDecimal("5000.00"), "MENSAL", LocalDate.of(2026, 12, 9), Optional.empty())));
  }

  @Quando("apenas o solicitante aceita a cotitularidade")
  public void aceitaSolicitante() {
    solicitacao.aceitarCotitular(
        new AceiteCotitular("52998224725", "1", "maria", Instant.now(), "1", "1"));
  }

  @Entao("a criação da conta ainda aguarda o outro titular")
  public void aguardaCotitular() {
    assertFalse(solicitacao.todosAceitaram());
  }

  @Quando("o outro titular aceita a cotitularidade")
  public void aceitaOutro() {
    solicitacao.aceitarCotitular(
        new AceiteCotitular("11144477735", "2", "joao", Instant.now(), "1", "1"));
  }

  @Entao("todos os aceites da abertura estão registrados")
  public void todosAceites() {
    assertTrue(solicitacao.todosAceitaram());
  }
}
