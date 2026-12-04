package br.com.cesbank.cesbank.aplicacao.credito.contratoemprestimo;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import br.com.cesbank.cesbank.aplicacao.credito.contratoemprestimo.spi.IOperacoesContaIntegracao;
import br.com.cesbank.cesbank.dominio.credito.contratoemprestimo.ContratoEmprestimo;
import br.com.cesbank.cesbank.dominio.credito.contratoemprestimo.spi.IContratoEmprestimoRepositorio;
import java.lang.reflect.Modifier;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class DebitoEmprestimoAbstratoTest {
  private final IContratoEmprestimoRepositorio repositorio =
      mock(IContratoEmprestimoRepositorio.class);
  private final IOperacoesContaIntegracao operacoes = mock(IOperacoesContaIntegracao.class);
  private final ContratoEmprestimo contrato = CobrancaParcelasServicoTest.contrato();
  private final Instant instante = Instant.parse("2026-11-28T12:00:00Z");
  private final List<String> etapas = new ArrayList<>();
  private final IOperacoesContaIntegracao.Resultado confirmacao =
      new IOperacoesContaIntegracao.Resultado("EFETIVADO", "debito-1");
  private final IllegalStateException falha = new IllegalStateException("Falha de teste");

  private DebitoEmprestimoAbstrato fluxo(String etapaComFalha) {
    when(operacoes.debitar("conta1", new BigDecimal("100.00"), "referencia-teste"))
        .thenAnswer(
            chamada -> {
              registrar("debitar", etapaComFalha);
              return confirmacao;
            });
    doAnswer(
            chamada -> {
              registrar("persistir", etapaComFalha);
              return null;
            })
        .when(repositorio)
        .alterar(contrato);
    return new DebitoEmprestimoAbstrato(repositorio, operacoes) {
      @Override
      protected PedidoDebito preparar(ContratoEmprestimo recebido, Instant quando) {
        assertSame(contrato, recebido);
        assertEquals(instante, quando);
        registrar("preparar", etapaComFalha);
        return new PedidoDebito(new BigDecimal("100.00"), "referencia-teste");
      }

      @Override
      protected void registrarResultado(
          ContratoEmprestimo recebido,
          IOperacoesContaIntegracao.Resultado resultado,
          Instant quando) {
        assertSame(contrato, recebido);
        assertSame(confirmacao, resultado);
        assertEquals(instante, quando);
        registrar("registrar", etapaComFalha);
      }
    };
  }

  private void registrar(String etapa, String etapaComFalha) {
    etapas.add(etapa);
    if (etapa.equals(etapaComFalha)) throw falha;
  }

  @Test
  void executaPreparacaoDebitoRegistroEPersistenciaNestaOrdem() {
    assertSame(confirmacao, fluxo("").executar(contrato, instante));
    assertEquals(List.of("preparar", "debitar", "registrar", "persistir"), etapas);
    verify(operacoes, times(1)).debitar(anyString(), any(), anyString());
    verify(repositorio, times(1)).alterar(contrato);
  }

  @ParameterizedTest
  @ValueSource(strings = {"preparar", "debitar", "registrar", "persistir"})
  void falhaInterrompeAsEtapasSeguintesEPreservaExcecaoOriginal(String etapaComFalha) {
    var processamento = fluxo(etapaComFalha);
    assertSame(
        falha,
        assertThrows(
            IllegalStateException.class, () -> processamento.executar(contrato, instante)));
    var sequencia = List.of("preparar", "debitar", "registrar", "persistir");
    assertEquals(sequencia.subList(0, sequencia.indexOf(etapaComFalha) + 1), etapas);
    if (etapaComFalha.equals("preparar")) verifyNoInteractions(operacoes);
    if (!etapaComFalha.equals("persistir")) verify(repositorio, never()).alterar(any());
  }

  @Test
  void argumentosNulosNaoDisparamEtapasOuIntegracao() {
    var processamento = fluxo("");
    assertThrows(NullPointerException.class, () -> processamento.executar(null, instante));
    assertThrows(NullPointerException.class, () -> processamento.executar(contrato, null));
    assertTrue(etapas.isEmpty());
    verifyNoInteractions(operacoes, repositorio);
  }

  @Test
  void construtorExigeAsDuasDependencias() {
    assertThrows(
        NullPointerException.class,
        () ->
            new DebitoEmprestimoAbstrato(null, operacoes) {
              protected PedidoDebito preparar(ContratoEmprestimo c, Instant i) {
                return new PedidoDebito(BigDecimal.ONE, "teste");
              }

              protected void registrarResultado(
                  ContratoEmprestimo c, IOperacoesContaIntegracao.Resultado r, Instant i) {}
            });
    assertThrows(
        NullPointerException.class,
        () ->
            new DebitoEmprestimoAbstrato(repositorio, null) {
              protected PedidoDebito preparar(ContratoEmprestimo c, Instant i) {
                return new PedidoDebito(BigDecimal.ONE, "teste");
              }

              protected void registrarResultado(
                  ContratoEmprestimo c, IOperacoesContaIntegracao.Resultado r, Instant i) {}
            });
  }

  @Test
  void metodoTemplateNaoPodeTerSuaSequenciaSobrescrita() throws Exception {
    assertTrue(
        Modifier.isFinal(
            DebitoEmprestimoAbstrato.class
                .getDeclaredMethod("executar", ContratoEmprestimo.class, Instant.class)
                .getModifiers()));
  }
}
