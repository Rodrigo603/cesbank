package br.com.cesbank.cesbank.infraestrutura.credito.contratoemprestimo;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import br.com.cesbank.cesbank.aplicacao.credito.contratoemprestimo.spi.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.spi.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.lancamentoconta.*;
import br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.contabancaria.ClienteOperacoesSessaoConsulta;
import br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.lancamentoconta.OperacoesContaAdaptador;
import dev.sauloaraujo.d5.framework.dominio.spi.ISegurancaServico;
import java.math.BigDecimal;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

/** Composição real dos adaptadores; segurança, contas e serviço financeiro são mocks. */
class CreditoIntegracaoTest {
  @Test
  void resolveSpisSemDuplicarOAdaptadorFinanceiroECompartilhaAIdentidadeDeF2() {
    var seguranca = mock(ISegurancaServico.class);
    when(seguranca.getUsuario()).thenReturn("cliente.login");
    var contas = mock(IContaBancariaRepositorio.class);
    var conta = mock(ContaBancaria.class);
    when(contas.buscarPorIdentificador(new ContaBancariaIdentificador("42"))).thenReturn(conta);
    when(conta.clientesTitulares()).thenReturn(java.util.Set.of("cliente.login"));
    when(conta.isAtiva()).thenReturn(true);
    when(conta.getDadosBancarios()).thenReturn(DadosBancarios.cesbank("0001", "9876543210"));
    var lancamentos = mock(LancamentoContaServico.class);
    when(lancamentos.movimentar(any(), any(), any(), anyString(), any(), anyString(), any()))
        .thenReturn(ResultadoMovimentacao.recusado(SituacaoMovimentacao.SALDO_INSUFICIENTE));
    try (var contexto = new AnnotationConfigApplicationContext()) {
      contexto.registerBean(ISegurancaServico.class, () -> seguranca);
      contexto.registerBean(IContaBancariaRepositorio.class, () -> contas);
      contexto.registerBean(LancamentoContaServico.class, () -> lancamentos);
      contexto.register(
          ClienteOperacoesSessaoConsulta.class,
          ClienteCreditoSessaoConsulta.class,
          OperacoesContaAdaptador.class);
      contexto.refresh();
      var identidade = contexto.getBean(IClienteCreditoConsulta.class);
      var financeiro = contexto.getBean(IOperacoesContaIntegracao.class);
      assertEquals(1, contexto.getBeansOfType(IClienteCreditoConsulta.class).size());
      assertEquals(1, contexto.getBeansOfType(IOperacoesContaIntegracao.class).size());
      assertInstanceOf(OperacoesContaAdaptador.class, financeiro);
      assertTrue(
          financeiro.consultarConta("42").titulares().contains(identidade.clienteAutenticado()));
      assertEquals(
          "SALDO_INSUFICIENTE",
          financeiro.debitar("42", new BigDecimal("88.85"), "parcela:7:1").situacao());
      verify(lancamentos)
          .movimentar(
              eq(new ContaBancariaIdentificador("42")),
              eq(NaturezaLancamento.DEBITO),
              eq(new Dinheiro(new BigDecimal("88.85"), "BRL")),
              eq("parcela:7:1"),
              eq(TipoLancamento.EMPRESTIMO),
              anyString(),
              any(Instant.class));
    }
  }
}
