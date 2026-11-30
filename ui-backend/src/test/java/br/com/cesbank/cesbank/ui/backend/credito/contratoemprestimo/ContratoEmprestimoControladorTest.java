package br.com.cesbank.cesbank.ui.backend.credito.contratoemprestimo;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class ContratoEmprestimoControladorTest {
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
