package br.com.cesbank.cesbank.infraestrutura.agendamentos.ocorrenciaexecucao;

import static org.junit.jupiter.api.Assertions.*;

import br.com.cesbank.cesbank.dominio.agendamentos.agendamento.*;
import br.com.cesbank.cesbank.dominio.agendamentos.ocorrenciaexecucao.*;
import br.com.cesbank.cesbank.infraestrutura.agendamentos.agendamento.*;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@DataJpaTest
class OcorrenciaExecucaoRepositorioTest {
  @Autowired IAgendamentoRepositorioJpa series;
  @Autowired IOcorrenciaExecucaoRepositorioJpa ocorrencias;
  @Autowired EntityManager em;
  @Autowired PlatformTransactionManager gerenteTransacoes;

  Agendamento serie() {
    return new Agendamento(
        Optional.empty(),
        "cliente1",
        "conta1",
        UUID.randomUUID().toString(),
        "assinatura",
        new RegraRecorrencia(
            LocalDate.of(2026, 12, 1), Frequencia.MENSAL, Optional.of(2), Optional.empty(), false),
        false);
  }

  @Test
  void preservaHistoricoEResultadoAposAtualizacao() {
    var rs = new AgendamentoRepositorio(series, em);
    var ro = new OcorrenciaExecucaoRepositorio(ocorrencias, series, em);
    var s = rs.incluir(serie());
    var id = s.getIdentificador().orElseThrow();
    var d = LocalDate.of(2026, 12, 1);
    var o =
        ro.incluir(
            OcorrenciaExecucao.nova(
                id,
                1,
                d,
                d,
                new DadosPagamento(TipoPagamento.PIX, "chave", new BigDecimal("10.00"))));
    var instante = d.atTime(10, 0).atZone(OcorrenciaExecucao.FUSO).toInstant();

    ro.bloquear(o.getIdentificador().orElseThrow());
    o.registrar(
        new ResultadoExecucao("TEMPORARIO", "Saldo insuficiente", Optional.empty()),
        instante,
        new PoliticaTentativas(3, 60));
    ro.alterar(o);
    em.flush();
    em.clear();
    o = ro.buscarPorIdentificador(o.getIdentificador().orElseThrow());

    assertEquals(1, o.getTentativas().size());
    assertEquals("10.00", o.getPagamento().valor().toPlainString());

    String referencia = o.getReferencia();
    o.registrar(
        new ResultadoExecucao("CONFIRMADO", "Efetivada", Optional.of("t1")),
        instante.plusSeconds(3600),
        new PoliticaTentativas(3, 60));
    ro.alterar(o);
    em.flush();
    em.clear();
    o = ro.buscarPorIdentificador(o.getIdentificador().orElseThrow());

    assertEquals(referencia, o.getReferencia());
    assertEquals(Optional.of("t1"), o.getTransacao());
    assertEquals(2, o.getTentativas().size());
    assertTrue(ro.trabalhos(instante.plusSeconds(7200), 100).isEmpty());
    assertEquals(1, ro.daSerie(id).size());
    assertTrue(rs.existePorRequisicao(s.getRequisicao()));
  }

  @Test
  void bancoImpedeNumeroDuplicadoNaSerie() {
    var s = new AgendamentoRepositorio(series, em).incluir(serie());
    var d = LocalDate.of(2026, 12, 1);
    var ro = new OcorrenciaExecucaoRepositorio(ocorrencias, series, em);
    ro.incluir(
        OcorrenciaExecucao.nova(
            s.getIdentificador().orElseThrow(),
            1,
            d,
            d,
            new DadosPagamento(TipoPagamento.PIX, "chave", new BigDecimal("10.00"))));
    em.flush();
    assertThrows(
        DataIntegrityViolationException.class,
        () -> {
          ro.incluir(
              OcorrenciaExecucao.nova(
                  s.getIdentificador().orElseThrow(),
                  1,
                  d,
                  d,
                  new DadosPagamento(TipoPagamento.PIX, "outra", new BigDecimal("10.00"))));
          em.flush();
        });
  }

  @Test
  @Transactional(propagation = Propagation.NOT_SUPPORTED)
  void bloqueioRecarregaEstadoDepoisDeOutraTransacao() throws Exception {
    var tx = new TransactionTemplate(gerenteTransacoes);
    var rs = new AgendamentoRepositorio(series, em);
    var ro = new OcorrenciaExecucaoRepositorio(ocorrencias, series, em);
    var d = LocalDate.of(2026, 12, 1);
    var id =
        tx.execute(
            t -> {
              var s = rs.incluir(serie());
              return ro.incluir(
                      OcorrenciaExecucao.nova(
                          s.getIdentificador().orElseThrow(),
                          1,
                          d,
                          d,
                          new DadosPagamento(TipoPagamento.PIX, "chave", new BigDecimal("10.00"))))
                  .getIdentificador()
                  .orElseThrow();
            });
    var carregou = new CountDownLatch(1);
    var atualizou = new CountDownLatch(1);
    try (var executor = Executors.newSingleThreadExecutor()) {
      var consulta =
          executor.submit(
              () ->
                  tx.execute(
                      t -> {
                        ro.buscarPorIdentificador(id);
                        carregou.countDown();
                        try {
                          assertTrue(atualizou.await(10, TimeUnit.SECONDS));
                        } catch (InterruptedException e) {
                          throw new IllegalStateException(e);
                        }
                        ro.bloquear(id);
                        return ro.buscarPorIdentificador(id).getSituacao();
                      }));
      assertTrue(carregou.await(10, TimeUnit.SECONDS));
      tx.executeWithoutResult(
          t -> {
            ro.bloquear(id);
            var o = ro.buscarPorIdentificador(id);
            o.cancelar(d.minusDays(1));
            ro.alterar(o);
          });
      atualizou.countDown();
      assertEquals(SituacaoOcorrencia.CANCELADA, consulta.get(10, TimeUnit.SECONDS));
    } finally {
      atualizou.countDown();
      tx.executeWithoutResult(
          t -> {
            var o = ro.buscarPorIdentificador(id);
            ro.excluir(id);
            rs.excluir(o.getAgendamento());
          });
    }
  }
}
