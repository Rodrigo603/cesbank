package br.com.cesbank.cesbank.ui.backend.operacoesbancarias.boleto;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.handler;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import br.com.cesbank.cesbank.aplicacao.operacoesbancarias.boleto.BoletoAplicacaoServico;
import br.com.cesbank.cesbank.aplicacao.operacoesbancarias.boleto.BoletoConsulta;
import br.com.cesbank.cesbank.aplicacao.operacoesbancarias.boleto.spi.IArquivosRecursoBoleto;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.BoletoServico;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.spi.IBoletoRepositorio;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.PagamentoBoletoServico;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.PoliticaLiquidacaoBoleto;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.rejeicaoboleto.RejeicaoBoletoServico;
import dev.sauloaraujo.d5.framework.aplicacao.impl.ConsultaResultado;

class BoletoControladorTest {
    @Test
    void distingueAListaExistenteDaPesquisaPaginadaD5() throws Exception {
        var aplicacao = mock(BoletoAplicacaoServico.class);
        when(aplicacao.listar()).thenReturn(List.of());
        when(aplicacao.pesquisar(any(BoletoConsulta.class))).thenReturn(new ConsultaResultado<>(List.of(), 0));
        var controlador = new BoletoControlador(mock(BoletoServico.class), aplicacao, mock(IBoletoRepositorio.class),
                mock(PagamentoBoletoServico.class), mock(RejeicaoBoletoServico.class),
                new PoliticaLiquidacaoBoleto(), 1, mock(IArquivosRecursoBoleto.class));
        var mvc = MockMvcBuilders.standaloneSetup(controlador).build();

        mvc.perform(get("/backend/operacoesbancarias/boleto/pesquisa"))
                .andExpect(status().isOk()).andExpect(handler().methodName("listar"));
        mvc.perform(get("/backend/operacoesbancarias/boleto/pesquisa").param("indicePagina", "1"))
                .andExpect(status().isOk()).andExpect(handler().methodName("pesquisa"));

        verify(aplicacao).listar();
        verify(aplicacao).pesquisar(any(BoletoConsulta.class));
    }
}
