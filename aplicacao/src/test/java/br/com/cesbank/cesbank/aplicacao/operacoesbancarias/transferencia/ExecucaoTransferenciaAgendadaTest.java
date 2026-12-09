package br.com.cesbank.cesbank.aplicacao.operacoesbancarias.transferencia;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import br.com.cesbank.cesbank.dominio.agendamentos.ocorrenciaexecucao.DadosPagamento;
import br.com.cesbank.cesbank.dominio.agendamentos.ocorrenciaexecucao.TipoPagamento;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.ContaBancariaIdentificador;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.DadosBancarios;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.Dinheiro;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.RecusaMovimentacao;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;

class ExecucaoTransferenciaAgendadaTest {
  static final String REFERENCIA = "ec9dfa64-7b3c-4a91-9f2e-426655440000";
  static final Instant INSTANTE = Instant.parse("2026-12-08T17:00:00Z");

  TransferenciaServico servico = mock(TransferenciaServico.class);
  ExecucaoTransferenciaAgendada execucao = new ExecucaoTransferenciaAgendada(servico);

  @Test
  void destinoPixUsaTipoEChaveDaF2() {
    assertEquals(
        DestinoTransferencia.porChave(TipoChavePix.EMAIL, "maria@exemplo.com"),
        ExecucaoTransferenciaAgendada.destino(TipoPagamento.PIX, "f2:pix:EMAIL:maria@exemplo.com"));
  }

  @Test
  void destinoTransferenciaUsaInstituicaoAgenciaENumero() {
    assertEquals(
        DestinoTransferencia.porDadosBancarios(new DadosBancarios("12345678", "0001", "2000000001")),
        ExecucaoTransferenciaAgendada.destino(
            TipoPagamento.TRANSFERENCIA, "f2:conta:12345678:0001:2000000001"));
  }

  @ParameterizedTest
  @CsvSource({
    "PIX, f2:conta:12345678:0001:2000000001",
    "PIX, f2:pix:EMAIL",
    "PIX, f2:pix:DESCONHECIDO:valor",
    "PIX, maria@exemplo.com",
    "TRANSFERENCIA, f2:pix:EMAIL:maria@exemplo.com",
    "TRANSFERENCIA, f2:conta:0001:2000000001",
    "TRANSFERENCIA, 12345678:0001:2000000001",
    "BOLETO, f2:conta:12345678:0001:2000000001"
  })
  void destinoForaDoFormatoPublicadoERecusado(TipoPagamento tipo, String destino) {
    assertThrows(
        IllegalArgumentException.class, () -> ExecucaoTransferenciaAgendada.destino(tipo, destino));
  }

  @Test
  void efetivadaConfirmaComIdentificadorDePontaAPonta() {
    var transferencia = mock(Transferencia.class);
    when(transferencia.getSituacao()).thenReturn(SituacaoTransacao.EFETIVADA);
    when(transferencia.getIdentificador())
        .thenReturn(Optional.of(new IdentificadorPontaAPonta("E12345678202612081700123456789ab")));
    when(servico.transferirAgendada(anyString(), any(), any())).thenReturn(transferencia);

    var resultado = executar("2000.00");

    assertEquals("CONFIRMADO", resultado.resultado());
    assertEquals(Optional.of("E12345678202612081700123456789ab"), resultado.transacao());
    var pedido = ArgumentCaptor.forClass(PedidoTransferencia.class);
    verify(servico).transferirAgendada(eq("u"), pedido.capture(), eq(INSTANTE));
    assertEquals(new IdRequisicao(REFERENCIA), pedido.getValue().idRequisicao());
    assertEquals(new ContaBancariaIdentificador("7"), pedido.getValue().contaOrigem());
    assertEquals(Dinheiro.reais("2000.00"), pedido.getValue().valor());
    assertTrue(pedido.getValue().confirmado());
  }

  @Test
  void recusaDaF2ETemporariaSemTransacao() {
    var transferencia = mock(Transferencia.class);
    when(transferencia.getSituacao()).thenReturn(SituacaoTransacao.REJEITADA);
    when(transferencia.getRecusa()).thenReturn(Optional.of(RecusaMovimentacao.SALDO_INSUFICIENTE));
    when(servico.transferirAgendada(anyString(), any(), any())).thenReturn(transferencia);

    var resultado = executar("2000.00");

    assertEquals("TEMPORARIO", resultado.resultado());
    assertTrue(resultado.motivo().startsWith("SaldoInsuficiente: "));
    assertTrue(resultado.transacao().isEmpty());
  }

  @Test
  void referenciaForaDoUuidVersao4ERecusada() {
    var pagamento =
        new DadosPagamento(
            TipoPagamento.TRANSFERENCIA,
            "f2:conta:12345678:0001:2000000001",
            new BigDecimal("10.00"));
    assertThrows(
        IllegalArgumentException.class,
        () -> execucao.executar("u", "7", pagamento, "ocorrencia-1", INSTANTE));
    verifyNoInteractions(servico);
  }

  br.com.cesbank.cesbank.dominio.agendamentos.ocorrenciaexecucao.ResultadoExecucao executar(
      String valor) {
    return execucao.executar(
        "u",
        "7",
        new DadosPagamento(
            TipoPagamento.TRANSFERENCIA, "f2:conta:12345678:0001:2000000001", new BigDecimal(valor)),
        REFERENCIA,
        INSTANTE);
  }
}
