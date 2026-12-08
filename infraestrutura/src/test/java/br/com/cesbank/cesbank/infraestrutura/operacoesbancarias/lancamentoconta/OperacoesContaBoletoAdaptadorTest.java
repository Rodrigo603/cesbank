package br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.lancamentoconta;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.BoletoIdentificador;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.spi.IContaBancariaRepositorio;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.lancamentoconta.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.lancamentoconta.spi.ILancamentoContaRepositorio;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.TransferenciaServico;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import org.junit.jupiter.api.Test;

class OperacoesContaBoletoAdaptadorTest {
  static final String PAGAMENTO = "0f8fad5b-d9cb-469f-a165-70867728950e";
  static final String REFERENCIA = LancamentoConta.PREFIXO_REFERENCIA_BOLETO + PAGAMENTO;
  IContaBancariaRepositorio contas = mock(IContaBancariaRepositorio.class);
  ILancamentoContaRepositorio lancamentos = mock(ILancamentoContaRepositorio.class);
  LancamentoContaServico movimentacoes = mock(LancamentoContaServico.class);
  TransferenciaServico limites = mock(TransferenciaServico.class);
  OperacoesContaBoletoAdaptador adaptador =
      new OperacoesContaBoletoAdaptador(contas, lancamentos, movimentacoes, limites);
  ContaBancariaIdentificador id = new ContaBancariaIdentificador("7");

  ContaBancaria conta(boolean ativa) {
    return new ContaBancaria(
        Optional.of(id),
        "u",
        DadosBancarios.cesbank("0001", "1000000001"),
        TipoConta.CACC,
        new Titular("Ulisses Demonstração", "52998224725"),
        ativa,
        Dinheiro.reais("1000.00"),
        Dinheiro.reais("0.00"),
        LimitesTransferencia.maximos(),
        Optional.empty());
  }

  PagamentoBoleto pagamento() {
    return new PagamentoBoleto(
        new PagamentoBoletoIdentificador(PAGAMENTO),
        new BoletoIdentificador("1b9d6bcd-bbfd-4b2d-9b5d-ab8dfbbd4bed"),
        "7",
        new PagamentoBoleto.Valores(
            new BigDecimal("250.00"), BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO),
        LocalDate.of(2026, 12, 7),
        "AUT-1");
  }

  @Test
  void titularDaContaAtivaEValidado() {
    when(contas.buscarPorIdentificador(id)).thenReturn(conta(true));
    assertDoesNotThrow(() -> adaptador.validarTitularidade("u", "7"));
  }

  @Test
  void contaDeOutroClienteNaoEEncontrada() {
    when(contas.buscarPorIdentificador(id)).thenReturn(conta(true));
    var erro =
        assertThrows(NoSuchElementException.class, () -> adaptador.validarTitularidade("maria", "7"));
    assertEquals(OperacoesContaBoletoAdaptador.CONTA_NAO_ENCONTRADA, erro.getMessage());
  }

  @Test
  void debitaOValorPagoComOTipoBoletoEAReferenciaDoPagamento() {
    when(contas.buscarPorIdentificador(id)).thenReturn(conta(true));
    when(limites.avaliarDebitoDiario(any(), any(), any())).thenReturn(Optional.empty());
    when(movimentacoes.movimentar(any(), any(), any(), any(), any(), any(), any()))
        .thenReturn(ResultadoMovimentacao.efetivado(new LancamentoContaIdentificador("9")));
    adaptador.debitar(pagamento());
    verify(contas).bloquear(id);
    verify(movimentacoes)
        .movimentar(
            eq(id),
            eq(NaturezaLancamento.DEBITO),
            eq(Dinheiro.reais("250.00")),
            eq(REFERENCIA),
            eq(TipoLancamento.OUTROS),
            eq(OperacoesContaBoletoAdaptador.DESCRICAO),
            any());
  }

  @Test
  void limiteDiarioExcedidoRecusaSemMovimentar() {
    when(contas.buscarPorIdentificador(id)).thenReturn(conta(true));
    when(limites.avaliarDebitoDiario(any(), any(), any()))
        .thenReturn(Optional.of(RecusaMovimentacao.LIMITE_DIARIO_EXCEDIDO));
    var erro = assertThrows(IllegalStateException.class, () -> adaptador.debitar(pagamento()));
    assertEquals(RecusaMovimentacao.LIMITE_DIARIO_EXCEDIDO.mensagem(), erro.getMessage());
    verifyNoInteractions(movimentacoes);
  }

  @Test
  void saldoInsuficienteRecusaOPagamento() {
    when(contas.buscarPorIdentificador(id)).thenReturn(conta(true));
    when(limites.avaliarDebitoDiario(any(), any(), any())).thenReturn(Optional.empty());
    when(movimentacoes.movimentar(any(), any(), any(), any(), any(), any(), any()))
        .thenReturn(ResultadoMovimentacao.recusado(SituacaoMovimentacao.SALDO_INSUFICIENTE));
    var erro = assertThrows(IllegalStateException.class, () -> adaptador.debitar(pagamento()));
    assertEquals(RecusaMovimentacao.SALDO_INSUFICIENTE.mensagem(), erro.getMessage());
  }

  @Test
  void pagamentoJaDebitadoNaoMovimentaDeNovo() {
    when(contas.buscarPorIdentificador(id)).thenReturn(conta(true));
    when(lancamentos.existePorReferencia(id, NaturezaLancamento.DEBITO, REFERENCIA)).thenReturn(true);
    adaptador.debitar(pagamento());
    verifyNoInteractions(movimentacoes);
    verify(limites, never()).avaliarDebitoDiario(any(), any(), any());
  }
}
