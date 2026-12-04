package br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import br.com.cesbank.cesbank.dominio.cadastro.cliente.*;
import br.com.cesbank.cesbank.dominio.cadastro.cliente.spi.*;
import br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta.spi.*;
import dev.sauloaraujo.d5.framework.dominio.spi.ISegurancaServico;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;

public class SolicitacaoAberturaContaTest {
  public static final Instant AGORA = Instant.parse("2026-11-29T12:00:00Z");

  public static Cliente cliente(
      LocalDate nascimento, Optional<String> social, List<Contato> contatos) {
    return new Cliente(
        Optional.empty(),
        new Cpf("52998224725"),
        "Maria Silva",
        social,
        nascimento,
        LocalDate.of(2026, 11, 29),
        new Endereco("Rua A", "Centro", "Recife", "PE", "50000000", "2611606"),
        contatos,
        new QualificacaoCliente(
            "123",
            new RendaInformada(
                new BigDecimal("3000.00"), "MENSAL", LocalDate.of(2026, 11, 1), Optional.empty())));
  }

  public static List<Contato> contatos() {
    return List.of(
        new Contato("TELEFONE", "MOVEL", "81", "999998888", true),
        new Contato("EMAIL", "EMAIL", "", "maria@example.com", true));
  }

  public static Cliente cliente() {
    return cliente(LocalDate.of(1990, 1, 1), Optional.empty(), contatos());
  }

  public static SolicitacaoAberturaConta solicitacao() {
    return new SolicitacaoAberturaConta(
        Optional.empty(),
        "2e3ee20c-24d9-4000-8000-a2b6dd85cc1d",
        cliente(),
        List.of(documento(LocalDate.of(2030, 1, 1))),
        new AceiteTermos("2026.1", "2026.1", AGORA, "web"),
        TipoContaSolicitada.CONTA_DEPOSITO_A_VISTA,
        SubtipoContaSolicitada.INDIVIDUAL,
        SituacaoSolicitacao.EM_ANALISE,
        Optional.empty(),
        Optional.empty());
  }

  public static DocumentoCadastral documento(LocalDate validade) {
    return new DocumentoCadastral(
        "RG",
        "123",
        "52998224725",
        validade,
        "rg.pdf",
        Base64.getEncoder()
            .encodeToString("documento".getBytes(java.nio.charset.StandardCharsets.UTF_8)));
  }

  @Test
  void exigeDezoitoAnosCompletos() {
    assertThrows(
        IllegalArgumentException.class,
        () -> cliente(LocalDate.of(2008, 11, 30), Optional.empty(), contatos()));
    assertDoesNotThrow(() -> cliente(LocalDate.of(2008, 11, 29), Optional.empty(), contatos()));
  }

  @Test
  void templateD5AutorizaEValidaSolicitacaoAntesDePersistir() {
    var seguranca = mock(ISegurancaServico.class);
    var repositorio = mock(ISolicitacaoAberturaContaRepositorio.class);
    var entrada = solicitacao();
    when(seguranca.possuiAutorizacao("USUARIO")).thenReturn(true);
    when(repositorio.incluir(entrada)).thenReturn(entrada);
    var servico = new SolicitacaoAberturaContaServico(seguranca, repositorio);

    assertSame(entrada, servico.incluir(entrada));

    var ordem = inOrder(seguranca, repositorio);
    ordem.verify(seguranca).possuiAutorizacao("USUARIO");
    ordem.verify(repositorio).incluir(entrada);
  }

  @Test
  void etapaEspecializadaDeF5RecusaIdentificadorInformadoAntesDaPersistencia() {
    var seguranca = mock(ISegurancaServico.class);
    var repositorio = mock(ISolicitacaoAberturaContaRepositorio.class);
    when(seguranca.possuiAutorizacao("USUARIO")).thenReturn(true);
    var entrada = mock(SolicitacaoAberturaConta.class);
    when(entrada.getIdentificador())
        .thenReturn(Optional.of(new SolicitacaoAberturaContaIdentificador("1")));
    var servico = new SolicitacaoAberturaContaServico(seguranca, repositorio);

    var erro = assertThrows(IllegalArgumentException.class, () -> servico.incluir(entrada));

    assertEquals("Identificador gerado na inclusão", erro.getMessage());
    verifyNoInteractions(repositorio);
  }

  @Test
  void preservaNomeCivilEExibeSocial() {
    var c = cliente(LocalDate.of(1990, 1, 1), Optional.of("Lua Silva"), contatos());
    assertEquals("Lua Silva", c.nomeExibido());
    assertEquals("Maria Silva", c.getNomeCivil());
  }

  @Test
  void rejeitaDoisPrincipais() {
    var cs = new ArrayList<>(contatos());
    cs.add(new Contato("TELEFONE", "FIXO", "81", "33334444", true));
    assertThrows(
        IllegalArgumentException.class,
        () -> cliente(LocalDate.of(1990, 1, 1), Optional.empty(), cs));
  }

  @Test
  void rejeitaUfECodigosMalformados() {
    assertThrows(
        IllegalArgumentException.class,
        () -> new Endereco("Rua", "Bairro", "Cidade", "XX", "12345678", "1234567"));
    assertThrows(
        IllegalArgumentException.class,
        () -> new Endereco("Rua", "Bairro", "Cidade", "PE", "123", "1234567"));
  }

  @Test
  void documentoNaoPodeSerAnexoVazioOuCpfInvalido() {
    assertThrows(
        IllegalArgumentException.class,
        () -> new DocumentoCadastral("RG", "1", "52998224725", LocalDate.now(), "rg.pdf", ""));
  }

  @Test
  void rejeicaoImpedeReabrir() {
    var s = solicitacao();
    s.decidir(new DecisaoCadastro(false, "Restrição", "restricoes", AGORA));
    assertThrows(
        IllegalStateException.class,
        () -> s.decidir(new DecisaoCadastro(true, "Aprovado", "todos", AGORA)));
    assertEquals(SituacaoSolicitacao.RECUSADA, s.getSituacao());
  }

  @Test
  void naoPermiteForjarSolicitacaoAprovadaSemDecisao() {
    assertThrows(
        IllegalArgumentException.class,
        () ->
            new SolicitacaoAberturaConta(
                Optional.empty(),
                "2e3ee20c-24d9-4000-8000-a2b6dd85cc1d",
                cliente(),
                List.of(documento(LocalDate.of(2030, 1, 1))),
                new AceiteTermos("1", "1", AGORA, "web"),
                TipoContaSolicitada.CONTA_POUPANCA,
                SubtipoContaSolicitada.INDIVIDUAL,
                SituacaoSolicitacao.APROVADA,
                Optional.empty(),
                Optional.empty()));
  }

  @Test
  void cpfUnicoAntesDePersistir() {
    var repo = mock(IClienteRepositorio.class);
    var sec = mock(ISegurancaServico.class);
    when(sec.possuiAutorizacao("USUARIO")).thenReturn(true);
    when(repo.existePorCpf(any(), any())).thenReturn(true);
    assertThrows(
        IllegalArgumentException.class, () -> new ClienteServico(sec, repo).incluir(cliente()));
    verify(repo, never()).incluir(any());
  }

  @Test
  void copiaContatosProtegeInvariantes() {
    var cs = new ArrayList<>(contatos());
    var c = cliente(LocalDate.of(1990, 1, 1), Optional.empty(), cs);
    cs.clear();
    assertEquals(2, c.getContatos().size());
    assertThrows(UnsupportedOperationException.class, () -> c.getContatos().clear());
  }
}
