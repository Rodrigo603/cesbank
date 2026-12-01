package br.com.cesbank.cesbank.ui.backend.chavespix.vinculochavepix;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import br.com.cesbank.cesbank.aplicacao.chavespix.vinculochavepix.*;
import br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix.*;
import dev.sauloaraujo.d5.framework.aplicacao.impl.ConsultaResultado;
import java.time.Instant;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class VinculoChavePixControladorTest {
  private static final String REQUEST_ID = "6c6496e7-d78f-4f66-87d1-fbfc7a508c1d";

  private static MockMvc mvc(VinculoChavePixServico dominio) {
    return MockMvcBuilders.standaloneSetup(
            new VinculoChavePixControlador(
                dominio, mock(VinculoChavePixAplicacaoServico.class)))
        .setControllerAdvice(new VinculoChavePixErroManipulador())
        .build();
  }

  @Test
  void cadastroRecebeSomentePedidoEDevolveEstadoPendente() throws Exception {
    var dominio = mock(VinculoChavePixServico.class);
    when(dominio.cadastrar(any(), any()))
        .thenReturn(
            new ResultadoRequisicaoChavePix(
                SituacaoRequisicaoChavePix.CONCLUIDA,
                Optional.of("17"),
                Optional.of("PENDENTE_CONFIRMACAO")));
    mvc(dominio)
        .perform(
            post("/backend/chavespix/vinculo-chave-pix/cadastrar")
                .contentType("application/json")
                .content(
                    "{\"requestId\":\""
                        + REQUEST_ID
                        + "\",\"conta\":\"conta1\",\"tipo\":\"EMAIL\","
                        + "\"valor\":\"cliente@cesbank.com\",\"motivo\":\"SOLICITADO_PELO_USUARIO\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.situacao").value("CONCLUIDA"))
        .andExpect(jsonPath("$.vinculo").value("17"))
        .andExpect(jsonPath("$.resultado").value("PENDENTE_CONFIRMACAO"));
    verify(dominio).cadastrar(
        argThat(
            pedido ->
                pedido.requestId().equals(REQUEST_ID)
                    && pedido.conta().equals("conta1")
                    && pedido.tipo() == TipoChavePix.EMAIL
                    && pedido.valor().orElseThrow().equals("cliente@cesbank.com")),
        any(Instant.class));
  }

  @Test
  void listaUsaConsultaD5EClienteEhImpostoPelaAplicacao() throws Exception {
    var dominio = mock(VinculoChavePixServico.class);
    var aplicacao = mock(VinculoChavePixAplicacaoServico.class);
    when(aplicacao.pesquisar(any()))
        .thenReturn(new ConsultaResultado<VinculoChavePixProjecao>(List.of(), 0));
    var controller = new VinculoChavePixControlador(dominio, aplicacao);
    MockMvcBuilders.standaloneSetup(controller)
        .setControllerAdvice(new VinculoChavePixErroManipulador())
        .build()
        .perform(get("/backend/chavespix/vinculo-chave-pix/pesquisa?conta=conta1&cliente=forjado"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.resultado.total").value(0));
    verify(aplicacao).pesquisar(argThat(consulta -> consulta.conta().orElseThrow().equals("conta1")));
  }

  @Test
  void consultaTerceiroRespondeSomenteDadosMascarados() throws Exception {
    var dominio = mock(VinculoChavePixServico.class);
    when(dominio.consultarTerceiro(any()))
        .thenReturn(
            new ResultadoConsultaChavePix(
                "Maria S. O.", "*********01", "Cesbank", "CONTA_CORRENTE"));
    mvc(dominio)
        .perform(
            post("/backend/chavespix/vinculo-chave-pix/consultar-terceiro")
                .contentType("application/json")
                .content("{\"tipo\":\"EMAIL\",\"valor\":\"cliente@cesbank.com\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.nomeMascarado").value("Maria S. O."))
        .andExpect(jsonPath("$.documentoMascarado").value("*********01"))
        .andExpect(jsonPath("$.numeroConta").doesNotExist());
  }

  @Test
  void indisponibilidadeDeIntegracaoResponde503SemInventarSucesso() throws Exception {
    var dominio = mock(VinculoChavePixServico.class);
    when(dominio.consultarConta("conta1"))
        .thenThrow(new IllegalStateException("Integração pendente: consulta de conta"));
    mvc(dominio)
        .perform(get("/backend/chavespix/vinculo-chave-pix/inclusao?conta=conta1"))
        .andExpect(status().isServiceUnavailable())
        .andExpect(jsonPath("$.codigo").value("IntegracaoPendente"));
  }
}