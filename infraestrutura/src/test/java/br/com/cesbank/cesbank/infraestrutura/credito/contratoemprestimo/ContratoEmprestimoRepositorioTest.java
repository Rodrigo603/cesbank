package br.com.cesbank.cesbank.infraestrutura.credito.contratoemprestimo;

import static org.junit.jupiter.api.Assertions.*;

import br.com.cesbank.cesbank.dominio.credito.contratoemprestimo.*;
import br.com.cesbank.cesbank.infraestrutura.credito.propostacredito.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

@DataJpaTest
class ContratoEmprestimoRepositorioTest {
  @Autowired private IContratoEmprestimoRepositorioJpa jpa;
  @Autowired private IPropostaCreditoRepositorioJpa propostas;
  @Autowired private jakarta.persistence.EntityManager em;

  @Test
  void preservaCronogramaHistoricoEAmortizacao() {
    var politica =
        new br.com.cesbank.cesbank.dominio.credito.propostacredito.PoliticaCredito(
            new java.math.BigDecimal("100.00"),
            new java.math.BigDecimal("50000.00"),
            3,
            48,
            new java.math.BigDecimal("0.01"),
            new java.math.BigDecimal("0.30"),
            30,
            30,
            new java.math.BigDecimal("20.00"),
            new java.math.BigDecimal("0.0038"),
            new java.math.BigDecimal("0.000082"),
            365,
            new java.math.BigDecimal("0.02"),
            new java.math.BigDecimal("0.01"));
    var c =
        new br.com.cesbank.cesbank.dominio.credito.propostacredito.PropostaCredito(
            java.util.Optional.empty(),
            "1",
            politica.condicoes(
                new java.math.BigDecimal("1000.00"),
                12,
                java.time.LocalDate.of(2026, 11, 29),
                java.time.LocalDate.of(2026, 12, 29)),
            politica,
            java.time.Instant.parse("2026-11-29T12:30:00Z"),
            "SIMULADA",
            java.util.Optional.empty(),
            java.util.Optional.empty());
    var p = new PropostaCreditoRepositorio(propostas).incluir(c);
    var instante = java.time.Instant.parse("2026-11-29T12:00:00Z");
    var contrato =
        ContratoEmprestimo.novo(
            "1",
            p.getIdentificador().orElseThrow().toString(),
            "conta1",
            p.getCondicoes(),
            p.getPolitica(),
            instante);
    var emAnalise =
        ContratoEmprestimo.emAnalise(
            "1",
            p.getIdentificador().orElseThrow().toString(),
            p.getCondicoes(),
            p.getPolitica(),
            instante);
    var repositorioAnalise = new ContratoEmprestimoRepositorio(jpa, propostas);
    var salvoEmAnalise = repositorioAnalise.incluir(emAnalise);
    em.flush();
    em.clear();
    var lidoEmAnalise =
        repositorioAnalise.buscarPorIdentificador(salvoEmAnalise.getIdentificador().orElseThrow());
    assertTrue(lidoEmAnalise.getContaVinculada().isEmpty());
    assertEquals(SituacaoContrato.EM_ANALISE, lidoEmAnalise.getSituacao());
    lidoEmAnalise.decidirAnalise(
        p.getCondicoes(),
        new br.com.cesbank.cesbank.dominio.credito.propostacredito.DecisaoCredito(
            "RECUSADO", "Restrição", instante));
    repositorioAnalise.alterar(lidoEmAnalise);
    em.flush();
    em.clear();
    assertEquals(
        SituacaoContrato.RECUSADO,
        repositorioAnalise
            .buscarPorIdentificador(salvoEmAnalise.getIdentificador().orElseThrow())
            .getSituacao());
    jpa.deleteById(Long.valueOf(salvoEmAnalise.getIdentificador().orElseThrow().toString()));
    em.flush();
    em.clear();
    contrato.ativar("credito", instante);
    var q =
        contrato.simularQuitacao(
            ModalidadeQuitacao.REDUZIR_PARCELA,
            new java.math.BigDecimal("200.00"),
            java.time.LocalDate.of(2026, 11, 29));
    var repo = new ContratoEmprestimoRepositorio(jpa, propostas);
    var salvo = repo.incluir(contrato);
    salvo.quitar(q, "562397fe-a75b-443a-85c7-d1657d10bc70", instante);
    repo.alterar(salvo);
    contrato = salvo;
    em.flush();
    em.clear();
    var lido = repo.buscarPorIdentificador(salvo.getIdentificador().orElseThrow());
    assertEquals(new java.math.BigDecimal("800.00"), lido.saldoPrincipal());
    assertEquals(contrato.getParcelas(), lido.getParcelas());
    assertEquals(contrato.getHistorico(), lido.getHistorico());
    assertEquals(contrato.getComandosProcessados(), lido.getComandosProcessados());
    var consultas = new ContratoEmprestimoAplicacaoRepositorio(jpa);
    var pagina =
        consultas.pesquisar(
            new br.com.cesbank.cesbank.aplicacao.credito.contratoemprestimo.spi
                .IContratoEmprestimoAplicacaoRepositorio.Consulta("1", 0, 20));
    assertEquals(1, pagina.getTotal());
    assertEquals("800.00", pagina.getProjecoes().getFirst().saldoPrincipal());
    assertEquals(
        0,
        consultas
            .pesquisar(
                new br.com.cesbank.cesbank.aplicacao.credito.contratoemprestimo.spi
                    .IContratoEmprestimoAplicacaoRepositorio.Consulta("outro-cliente", 0, 20))
            .getTotal());
  }
}
