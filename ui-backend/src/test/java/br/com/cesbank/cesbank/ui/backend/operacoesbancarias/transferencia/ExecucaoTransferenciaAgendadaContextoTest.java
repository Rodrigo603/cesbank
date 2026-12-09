package br.com.cesbank.cesbank.ui.backend.operacoesbancarias.transferencia;

import static org.junit.jupiter.api.Assertions.*;

import br.com.cesbank.cesbank.aplicacao.operacoesbancarias.transferencia.ExecucaoTransferenciaAgendada;
import br.com.cesbank.cesbank.dominio.agendamentos.ocorrenciaexecucao.DadosPagamento;
import br.com.cesbank.cesbank.dominio.agendamentos.ocorrenciaexecucao.ResultadoExecucao;
import br.com.cesbank.cesbank.dominio.agendamentos.ocorrenciaexecucao.TipoPagamento;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.ContaBancaria;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.DadosBancarios;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.Dinheiro;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.spi.IContaBancariaRepositorio;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.lancamentoconta.TipoLancamento;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.lancamentoconta.NaturezaLancamento;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.lancamentoconta.spi.ILancamentoContaRepositorio;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.IdRequisicao;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.IdentificadorPontaAPonta;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.SituacaoTransacao;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.TransferenciaServico;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.spi.ITransferenciaRepositorio;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.NoSuchElementException;
import java.util.UUID;
import java.util.function.Supplier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest(
    properties = {
      "spring.datasource.url=jdbc:h2:mem:f002-agendada;DB_CLOSE_DELAY=-1",
      "spring.datasource.username=sa",
      "spring.datasource.password=",
      "spring.jpa.hibernate.ddl-auto=create-drop",
      "cesbank.agendamentos.ativo=false"
    })
class ExecucaoTransferenciaAgendadaContextoTest {
  static final Instant TARDE = Instant.parse("2026-12-08T17:00:00Z");

  @Autowired TransferenciaServico transferencias;
  @Autowired ITransferenciaRepositorio registro;
  @Autowired IContaBancariaRepositorio contas;
  @Autowired ILancamentoContaRepositorio lancamentos;
  @Autowired PlatformTransactionManager gerenciador;

  ExecucaoTransferenciaAgendada execucao;
  TransactionTemplate transacao;

  @BeforeEach
  void preparar() {
    SecurityContextHolder.clearContext();
    execucao = new ExecucaoTransferenciaAgendada(transferencias);
    transacao = new TransactionTemplate(gerenciador);
  }

  ContaBancaria conta(String numero) {
    return contas.buscarPorDadosBancarios(DadosBancarios.cesbank("0001", numero));
  }

  String id(String numero) {
    return conta(numero).getIdentificador().orElseThrow().toString();
  }

  <T> T emTransacao(Supplier<T> acao) {
    return transacao.execute(estado -> acao.get());
  }

  ResultadoExecucao executar(String cliente, String origem, String destino, String valor, String ref) {
    var pagamento =
        new DadosPagamento(
            TipoPagamento.TRANSFERENCIA,
            "f2:conta:" + DadosBancarios.INSTITUICAO_CESBANK + ":0001:" + destino,
            new BigDecimal(valor));
    return emTransacao(() -> execucao.executar(cliente, id(origem), pagamento, ref, TARDE));
  }

  @Test
  void confirmaSemSessaoEARepeticaoNaoDebitaDeNovo() {
    var origem = conta("1000000001").getSaldo();
    var destino = conta("2000000001").getSaldo();
    var referencia = UUID.randomUUID().toString();

    var primeira = executar("u", "1000000001", "2000000001", "150.00", referencia);
    var segunda = executar("u", "1000000001", "2000000001", "150.00", referencia);

    assertEquals("CONFIRMADO", primeira.resultado());
    assertEquals(primeira.transacao(), segunda.transacao());
    var valor = Dinheiro.reais("150.00");
    assertEquals(origem.subtrair(valor), conta("1000000001").getSaldo());
    assertEquals(destino.somar(valor), conta("2000000001").getSaldo());
    var transferencia =
        emTransacao(
            () ->
                registro.buscarPorIdentificador(
                    new IdentificadorPontaAPonta(primeira.transacao().orElseThrow())));
    assertEquals(SituacaoTransacao.EFETIVADA, transferencia.getSituacao());
    assertEquals(new IdRequisicao(referencia), transferencia.getIdRequisicao());
    var lancamento =
        emTransacao(
            () ->
                lancamentos.buscarPorIdentificador(
                    lancamentos.identificarPorReferencia(
                        conta("1000000001").getIdentificador().orElseThrow(),
                        NaturezaLancamento.DEBITO,
                        primeira.transacao().orElseThrow())));
    assertEquals(TipoLancamento.TRANSFERENCIA_MESMA_INSTITUICAO, lancamento.getTipo());
  }

  @Test
  void recusaETemporariaSemGravarATransferenciaNemMovimentar() {
    var saldo = conta("2000000001").getSaldo();
    var referencia = UUID.randomUUID().toString();

    var resultado = executar("maria", "2000000001", "1000000001", "500.00", referencia);

    assertEquals("TEMPORARIO", resultado.resultado());
    assertTrue(resultado.motivo().startsWith("SaldoInsuficiente"));
    assertTrue(resultado.transacao().isEmpty());
    assertFalse(emTransacao(() -> registro.existePorIdRequisicao(new IdRequisicao(referencia))));
    assertEquals(saldo, conta("2000000001").getSaldo());
  }

  @Test
  void contaDeOutroClienteNaoEMovimentada() {
    var saldo = conta("1000000001").getSaldo();
    var referencia = UUID.randomUUID().toString();

    assertThrows(
        NoSuchElementException.class,
        () -> executar("maria", "1000000001", "2000000001", "10.00", referencia));

    assertEquals(saldo, conta("1000000001").getSaldo());
    assertFalse(emTransacao(() -> registro.existePorIdRequisicao(new IdRequisicao(referencia))));
  }
}
