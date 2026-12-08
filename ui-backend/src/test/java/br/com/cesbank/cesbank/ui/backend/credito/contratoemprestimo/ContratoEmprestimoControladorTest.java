package br.com.cesbank.cesbank.ui.backend.credito.contratoemprestimo;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class ContratoEmprestimoControladorTest {
  @org.junit.jupiter.api.Test
  void recursoNaoInventaContaAntesDaLiberacaoEPreservaContaAtiva() {
    var pendente =
        new br.com.cesbank.cesbank.aplicacao.credito.contratoemprestimo.ContratoEmprestimoProjecao(
            "1",
            "APROVADO",
            java.util.Optional.empty(),
            "1000.00",
            "0.00",
            java.util.List.of(),
            java.util.List.of());
    org.junit.jupiter.api.Assertions.assertFalse(
        ContratoEmprestimoRecurso.de(pendente).containsKey("conta"));
    var ativo =
        new br.com.cesbank.cesbank.aplicacao.credito.contratoemprestimo.ContratoEmprestimoProjecao(
            "1",
            "ATIVO",
            java.util.Optional.of("42"),
            "1000.00",
            "1000.00",
            java.util.List.of(),
            java.util.List.of());
    org.junit.jupiter.api.Assertions.assertEquals(
        "42", ContratoEmprestimoRecurso.de(ativo).get("conta"));
  }

  @SuppressWarnings("unchecked")
  private static <T> ObjectProvider<T> provedor(T instancia) {
    ObjectProvider<T> provedor = mock(ObjectProvider.class);
    when(provedor.getIfAvailable()).thenReturn(instancia);
    return provedor;
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.CsvSource({
    "outro,true,true,42", "cliente.login,false,true,42",
    "cliente.login,true,false,42", "cliente.login,true,true,99"
  })
  void contaSelecionadaAindaEValidadaNoServidor(
      String titular, boolean ativa, boolean mesmaInstituicao, String contaRetornada)
      throws Exception {
    var propostas =
        mock(
            br.com.cesbank.cesbank.dominio.credito.propostacredito.spi.IPropostaCreditoRepositorio
                .class);
    var contratos =
        mock(
            br.com.cesbank.cesbank.dominio.credito.contratoemprestimo.spi
                .IContratoEmprestimoRepositorio.class);
    var operacoes =
        mock(
            br.com.cesbank.cesbank.aplicacao.credito.contratoemprestimo.spi
                .IOperacoesContaIntegracao.class);
    var identidade =
        mock(
            br.com.cesbank.cesbank.aplicacao.credito.contratoemprestimo.spi.IClienteCreditoConsulta
                .class);
    when(identidade.clienteAutenticado()).thenReturn("cliente.login");
    var dados =
        mock(br.com.cesbank.cesbank.dominio.credito.propostacredito.spi.IDadosAnaliseCredito.class);
    when(dados.consultar("cliente.login"))
        .thenReturn(
            new br.com.cesbank.cesbank.dominio.credito.propostacredito.spi.IDadosAnaliseCredito
                .Dados(
                new java.math.BigDecimal("5000.00"),
                new java.math.BigDecimal("1000.00"),
                java.util.List.of()));
    var agora = java.time.Instant.now();
    var hoje = agora.atZone(java.time.ZoneId.of("America/Sao_Paulo")).toLocalDate();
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
    var id =
        new br.com.cesbank.cesbank.dominio.credito.propostacredito.PropostaCreditoIdentificador(
            "7");
    var proposta =
        new br.com.cesbank.cesbank.dominio.credito.propostacredito.PropostaCredito(
            java.util.Optional.of(id),
            "cliente.login",
            new br.com.cesbank.cesbank.dominio.credito.propostacredito.CondicoesEmprestimo(
                new java.math.BigDecimal("1000.00"),
                12,
                new java.math.BigDecimal("0.01"),
                hoje,
                hoje.plusDays(31),
                new java.math.BigDecimal("20.00"),
                new java.math.BigDecimal("0.0038"),
                new java.math.BigDecimal("0.000082"),
                365),
            politica,
            agora.plusSeconds(1800),
            "APROVADA",
            java.util.Optional.of(
                new br.com.cesbank.cesbank.dominio.credito.propostacredito.DecisaoCredito(
                    "APROVADO", "Critérios atendidos", agora)),
            java.util.Optional.empty());
    when(propostas.buscarPorIdentificador(id)).thenReturn(proposta);
    when(contratos.ativosDoCliente("cliente.login")).thenReturn(java.util.List.of());
    when(operacoes.consultarConta("42"))
        .thenReturn(
            new br.com.cesbank.cesbank.aplicacao.credito.contratoemprestimo.spi
                .IOperacoesContaIntegracao.Conta(
                contaRetornada, java.util.Set.of(titular), ativa, mesmaInstituicao));
    var controlador =
        new ContratoEmprestimoControlador(
            propostas,
            contratos,
            mock(
                br.com.cesbank.cesbank.aplicacao.credito.contratoemprestimo.spi
                    .IContratoEmprestimoAplicacaoRepositorio.class),
            provedor(operacoes),
            provedor(identidade),
            provedor(dados),
            mock(dev.sauloaraujo.d5.framework.dominio.spi.ISegurancaServico.class));
    var mvc =
        MockMvcBuilders.standaloneSetup(controlador)
            .setControllerAdvice(new ContratoEmprestimoErroManipulador())
            .build();
    mvc.perform(
            post("/backend/credito/proposta-credito/7/contratar")
                .contentType("application/json")
                .content("{\"conta\":\"42\",\"valorAceito\":\"1000.00\"}"))
        .andExpect(status().isUnprocessableEntity());
    verify(operacoes).consultarConta("42");
    verify(operacoes, never()).creditar(anyString(), any(), anyString());
    verify(contratos, never()).incluir(any());
  }

  @SuppressWarnings("unchecked")
  private static <T> ObjectProvider<T> vazio() {
    return mock(ObjectProvider.class);
  }

  @Test
  void dependenciaAusenteResponde503SemInventarResultado() throws Exception {
    var c =
        new ContratoEmprestimoControlador(
            mock(
                br.com.cesbank.cesbank.dominio.credito.propostacredito.spi
                    .IPropostaCreditoRepositorio.class),
            mock(
                br.com.cesbank.cesbank.dominio.credito.contratoemprestimo.spi
                    .IContratoEmprestimoRepositorio.class),
            mock(
                br.com.cesbank.cesbank.aplicacao.credito.contratoemprestimo.spi
                    .IContratoEmprestimoAplicacaoRepositorio.class),
            vazio(),
            vazio(),
            vazio(),
            mock(dev.sauloaraujo.d5.framework.dominio.spi.ISegurancaServico.class));
    var mvc =
        MockMvcBuilders.standaloneSetup(c)
            .setControllerAdvice(new ContratoEmprestimoErroManipulador())
            .build();
    mvc.perform(get("/backend/credito/contrato-emprestimo/pesquisa"))
        .andExpect(status().isServiceUnavailable())
        .andExpect(jsonPath("$.codigo").value("IntegracaoPendente"))
        .andExpect(jsonPath("$.identificadorRequisicao").isNotEmpty())
        .andExpect(jsonPath("$.mensagem").isNotEmpty());
  }
}
