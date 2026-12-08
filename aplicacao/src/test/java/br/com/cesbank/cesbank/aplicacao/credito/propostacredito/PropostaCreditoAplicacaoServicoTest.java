package br.com.cesbank.cesbank.aplicacao.credito.propostacredito;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import br.com.cesbank.cesbank.aplicacao.credito.contratoemprestimo.spi.IClienteCreditoConsulta;
import br.com.cesbank.cesbank.dominio.credito.contratoemprestimo.*;
import br.com.cesbank.cesbank.dominio.credito.contratoemprestimo.spi.IContratoEmprestimoRepositorio;
import br.com.cesbank.cesbank.dominio.credito.propostacredito.*;
import br.com.cesbank.cesbank.dominio.credito.propostacredito.spi.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;

class PropostaCreditoAplicacaoServicoTest {
  private static PoliticaCredito politica() {
    return new PoliticaCredito(
        new BigDecimal("100.00"),
        new BigDecimal("50000.00"),
        3,
        48,
        new BigDecimal("0.01"),
        new BigDecimal("0.30"),
        30,
        30,
        new BigDecimal("20.00"),
        new BigDecimal("0.0038"),
        new BigDecimal("0.000082"),
        365,
        new BigDecimal("0.02"),
        new BigDecimal("0.01"));
  }

  @Test
  void analiseUsaRendaConsultadaECompromissosPersistidos() {
    var propostas = mock(IPropostaCreditoRepositorio.class);
    var contratos = mock(IContratoEmprestimoRepositorio.class);
    var parametros = mock(IParametrosCredito.class);
    var dados = mock(IDadosAnaliseCredito.class);
    var identidade = mock(IClienteCreditoConsulta.class);
    when(identidade.clienteAutenticado()).thenReturn("1");
    var instante = Instant.parse("2026-11-29T12:00:00Z");
    var politica = politica();
    var p =
        new PropostaCredito(
            Optional.of(new PropostaCreditoIdentificador("1")),
            "1",
            politica.condicoes(
                new BigDecimal("1000.00"),
                12,
                LocalDate.of(2026, 11, 29),
                LocalDate.of(2026, 12, 29)),
            politica,
            instante.plusSeconds(1800),
            "SIMULADA",
            Optional.empty(),
            Optional.empty());
    when(propostas.buscarPorIdentificador(any())).thenReturn(p);
    when(dados.consultar("1"))
        .thenReturn(
            new IDadosAnaliseCredito.Dados(
                new BigDecimal("1000.00"), new BigDecimal("900.00"), List.of()));
    var ativo = mock(ContratoEmprestimo.class);
    when(ativo.getParcelas())
        .thenReturn(
            List.of(
                new ParcelaEmprestimo(
                    1,
                    LocalDate.of(2026, 12, 29),
                    new BigDecimal("300.00"),
                    BigDecimal.ZERO,
                    new BigDecimal("300.00"),
                    SituacaoParcela.PENDENTE,
                    Optional.empty())));
    when(contratos.ativosDoCliente("1")).thenReturn(List.of(ativo));
    when(contratos.incluir(any()))
        .thenAnswer(
            inv -> {
              ContratoEmprestimo contrato = inv.getArgument(0);
              assertEquals(SituacaoContrato.EM_ANALISE, contrato.getSituacao());
              assertTrue(contrato.getContaVinculada().isEmpty());
              return contrato;
            });
    var servico =
        new PropostaCreditoAplicacaoServico(propostas, contratos, parametros, dados, identidade);
    assertEquals(
        "RECUSADA",
        servico.analisar(new PropostaCreditoIdentificador("1"), instante).getSituacao());
    verify(propostas).bloquearCliente("1");
    verify(dados).consultar("1");
    verify(propostas).alterar(p);
    verify(contratos)
        .alterar(
            argThat(
                c ->
                    c.getSituacao() == SituacaoContrato.RECUSADO
                        && c.getHistorico()
                            .getLast()
                            .motivo()
                            .equals(p.getDecisao().orElseThrow().motivo())));
  }
}
