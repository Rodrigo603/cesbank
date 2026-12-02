package br.com.cesbank.cesbank.infraestrutura.agendamentos.agendamento;

import static org.junit.jupiter.api.Assertions.*;

import br.com.cesbank.cesbank.dominio.agendamentos.agendamento.*;
import br.com.cesbank.cesbank.dominio.agendamentos.ocorrenciaexecucao.*;
import br.com.cesbank.cesbank.infraestrutura.agendamentos.ocorrenciaexecucao.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

@DataJpaTest
class AgendamentoAplicacaoRepositorioTest {
  @Autowired IAgendamentoRepositorioJpa series;
  @Autowired IOcorrenciaExecucaoRepositorioJpa ocorrencias;
  @Autowired jakarta.persistence.EntityManager em;
  @Autowired org.springframework.transaction.PlatformTransactionManager gerenteTransacoes;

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
  void historicoDaSerieCarregaTodasAsOcorrenciasEmUmaConsulta() {
    var rs = new AgendamentoRepositorio(series, em);
    var ro = new OcorrenciaExecucaoRepositorio(ocorrencias, series, em);
    var id = rs.incluir(serie()).getIdentificador().orElseThrow();
    var d = LocalDate.of(2026, 12, 1);
    var pagamento = new DadosPagamento(TipoPagamento.PIX, "chave", new BigDecimal("10.00"));
    var primeira = ro.incluir(OcorrenciaExecucao.nova(id, 1, d, d, pagamento));
    primeira.registrar(
        new ResultadoExecucao("TEMPORARIO", "Sem saldo", Optional.empty()),
        d.atTime(10, 0).atZone(OcorrenciaExecucao.FUSO).toInstant(),
        new PoliticaTentativas(3, 60));
    ro.alterar(primeira);
    ro.incluir(OcorrenciaExecucao.nova(id, 2, d.plusMonths(1), d.plusMonths(1), pagamento));
    em.flush();
    em.clear();
    var estatisticas =
        em.getEntityManagerFactory().unwrap(org.hibernate.SessionFactory.class).getStatistics();
    boolean habilitadas = estatisticas.isStatisticsEnabled();
    estatisticas.setStatisticsEnabled(true);
    estatisticas.clear();
    try {
      var todas = new AgendamentoAplicacaoRepositorio(series, ocorrencias).ocorrenciasDaSerie(id);
      assertEquals(2, todas.size());
      assertEquals(1, todas.getFirst().tentativas().size());
      assertEquals(2, todas.getLast().numero());
      assertEquals(1, estatisticas.getPrepareStatementCount());
    } finally {
      estatisticas.setStatisticsEnabled(habilitadas);
    }
  }

  @Test
  void projecaoFiltraClienteEPagina() {
    var salvo = new AgendamentoRepositorio(series, em).incluir(serie());
    em.flush();
    em.clear();
    var consultas = new AgendamentoAplicacaoRepositorio(series, ocorrencias);
    var pagina =
        consultas.pesquisar(
            br.com.cesbank.cesbank.aplicacao.agendamentos.agendamento.AgendamentoConsulta.doCliente(
                "cliente1", 0, 20));
    assertEquals(1, pagina.getTotal());
    assertEquals(
        salvo.getIdentificador().orElseThrow().toString(),
        pagina.getProjecoes().getFirst().identificador());
    assertEquals(
        0,
        consultas
            .pesquisar(
                br.com.cesbank.cesbank.aplicacao.agendamentos.agendamento.AgendamentoConsulta
                    .doCliente("terceiro", 0, 20))
            .getTotal());
  }
}
