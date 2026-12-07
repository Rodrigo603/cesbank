package br.com.cesbank.cesbank.ui.backend.credito.propostacredito;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class PropostaCreditoControladorTest {
  @Test
  void simulaComDinheiroTextualEDatasNoContratoHttp() throws Exception {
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
    var propostas =
        mock(
            br.com.cesbank.cesbank.dominio.credito.propostacredito.spi.IPropostaCreditoRepositorio
                .class);
    when(propostas.incluir(any()))
        .thenAnswer(
            invocacao -> {
              br.com.cesbank.cesbank.dominio.credito.propostacredito.PropostaCredito p =
                  invocacao.getArgument(0);
              return new br.com.cesbank.cesbank.dominio.credito.propostacredito.PropostaCredito(
                  java.util.Optional.of(
                      new br.com.cesbank.cesbank.dominio.credito.propostacredito
                          .PropostaCreditoIdentificador("1")),
                  p.getCliente(),
                  p.getCondicoes(),
                  p.getPolitica(),
                  p.getExpiraEm(),
                  p.getSituacao(),
                  p.getDecisao(),
                  p.getContrato());
            });
    var parametros =
        mock(br.com.cesbank.cesbank.dominio.credito.propostacredito.spi.IParametrosCredito.class);
    when(parametros.vigente("cliente.login")).thenReturn(politica);
    var identidade =
        mock(
            br.com.cesbank.cesbank.aplicacao.credito.contratoemprestimo.spi.IClienteCreditoConsulta
                .class);
    when(identidade.clienteAutenticado()).thenReturn("cliente.login");
    var c =
        new PropostaCreditoControlador(
            propostas,
            mock(
                br.com.cesbank.cesbank.dominio.credito.contratoemprestimo.spi
                    .IContratoEmprestimoRepositorio.class),
            provedor(parametros),
            provedor(
                mock(
                    br.com.cesbank.cesbank.dominio.credito.propostacredito.spi.IDadosAnaliseCredito
                        .class)),
            provedor(identidade));
    var mvc =
        MockMvcBuilders.standaloneSetup(c)
            .setControllerAdvice(new PropostaCreditoErroManipulador())
            .build();
    var primeiro = java.time.LocalDate.now(java.time.ZoneId.of("America/Sao_Paulo")).plusDays(31);
    mvc.perform(
            post("/backend/credito/proposta-credito/simular")
                .contentType("application/json")
                .content(
                    "{\"valor\":\"1000.00\",\"meses\":12,\"primeiroVencimento\":\""
                        + primeiro
                        + "\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.valor").value("1000.00"))
        .andExpect(jsonPath("$.parcela").value("88.85"))
        .andExpect(jsonPath("$.parcelas[0].vencimento").value(primeiro.toString()));
    verify(parametros).vigente("cliente.login");
    verify(propostas).incluir(argThat(p -> p.getCliente().equals("cliente.login")));
  }

  @SuppressWarnings("unchecked")
  private static <T> ObjectProvider<T> provedor(T instancia) {
    ObjectProvider<T> p = mock(ObjectProvider.class);
    when(p.getIfAvailable()).thenReturn(instancia);
    return p;
  }

  @SuppressWarnings("unchecked")
  private static <T> ObjectProvider<T> vazio() {
    return mock(ObjectProvider.class);
  }

  @Test
  void dependenciaAusenteResponde503SemInventarResultado() throws Exception {
    var c =
        new PropostaCreditoControlador(
            mock(
                br.com.cesbank.cesbank.dominio.credito.propostacredito.spi
                    .IPropostaCreditoRepositorio.class),
            mock(
                br.com.cesbank.cesbank.dominio.credito.contratoemprestimo.spi
                    .IContratoEmprestimoRepositorio.class),
            vazio(),
            vazio(),
            vazio());
    var mvc =
        MockMvcBuilders.standaloneSetup(c)
            .setControllerAdvice(new PropostaCreditoErroManipulador())
            .build();
    mvc.perform(get("/backend/credito/proposta-credito/inclusao"))
        .andExpect(status().isServiceUnavailable())
        .andExpect(jsonPath("$.codigo").value("IntegracaoPendente"))
        .andExpect(jsonPath("$.identificadorRequisicao").isNotEmpty())
        .andExpect(jsonPath("$.mensagem").isNotEmpty());
  }
}
