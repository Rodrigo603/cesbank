package br.com.cesbank.cesbank.ui.backend.agendamentos.agendamento;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import br.com.cesbank.cesbank.aplicacao.agendamentos.agendamento.*;
import br.com.cesbank.cesbank.aplicacao.agendamentos.agendamento.spi.*;
import br.com.cesbank.cesbank.dominio.agendamentos.agendamento.*;
import br.com.cesbank.cesbank.dominio.agendamentos.agendamento.spi.*;
import br.com.cesbank.cesbank.dominio.agendamentos.ocorrenciaexecucao.*;
import br.com.cesbank.cesbank.dominio.agendamentos.ocorrenciaexecucao.spi.*;
import dev.sauloaraujo.d5.framework.aplicacao.impl.ConsultaResultado;
import dev.sauloaraujo.d5.framework.dominio.spi.ISegurancaServico;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class AgendamentoControladorTest {
  @SuppressWarnings("unchecked")
  static <T> ObjectProvider<T> provedor(T instancia) {
    ObjectProvider<T> p = mock(ObjectProvider.class);
    when(p.getIfAvailable()).thenReturn(instancia);
    return p;
  }

  @SuppressWarnings("unchecked")
  static <T> ObjectProvider<T> vazio() {
    return mock(ObjectProvider.class);
  }

  IAgendamentoRepositorio series = mock(IAgendamentoRepositorio.class);
  IOcorrenciaExecucaoRepositorio ocorrencias = mock(IOcorrenciaExecucaoRepositorio.class);
  IAgendamentoAplicacaoRepositorio consultas = mock(IAgendamentoAplicacaoRepositorio.class);
  ISegurancaServico seguranca = mock(ISegurancaServico.class);
  IContaAgendamentoConsulta contas = mock(IContaAgendamentoConsulta.class);

  AgendamentoServico dominio(boolean identidade) {
    when(seguranca.possuiAutorizacao(anyString())).thenReturn(true);
    return new AgendamentoServico(
        seguranca,
        series,
        ocorrencias,
        identidade ? Optional.of(() -> "cliente1") : Optional.empty(),
        Optional.of(contas),
        Optional.of(d -> true));
  }

  AgendamentoControlador controlador(AgendamentoServico d) {
    return new AgendamentoControlador(d, new AgendamentoAplicacaoServico(consultas, d));
  }

  MockMvc mvc(AgendamentoServico d) {
    return MockMvcBuilders.standaloneSetup(controlador(d))
        .setControllerAdvice(new AgendamentoErroManipulador())
        .build();
  }

  Agendamento serie(String cliente) {
    return new Agendamento(
        Optional.of(new AgendamentoIdentificador("1")),
        cliente,
        "conta1",
        UUID.randomUUID().toString(),
        "assinatura",
        new RegraRecorrencia(
            LocalDate.of(2026, 12, 1),
            Frequencia.AVULSA,
            Optional.empty(),
            Optional.empty(),
            false),
        false);
  }

  @Test
  void dependenciaAusenteResponde503() throws Exception {
    mvc(dominio(false))
        .perform(get("/backend/agendamentos/agendamento/inclusao"))
        .andExpect(status().isServiceUnavailable())
        .andExpect(jsonPath("$.codigo").value("IntegracaoPendente"));
  }

  @Test
  void programaSomenteParaClienteAutenticado() throws Exception {
    when(series.incluir(any()))
        .thenAnswer(
            i -> {
              Agendamento a = i.getArgument(0);
              return new Agendamento(
                  Optional.of(new AgendamentoIdentificador("1")),
                  a.getCliente(),
                  a.getConta(),
                  a.getRequisicao(),
                  a.getAssinatura(),
                  a.getRegra(),
                  false);
            });
    var data = LocalDate.now(OcorrenciaExecucao.FUSO).plusDays(5);
    mvc(dominio(true))
        .perform(
            post("/backend/agendamentos/agendamento/programar")
                .contentType("application/json")
                .content(
                    """
                    {"requisicao":"d83a8085-d6df-4d3a-9961-d42d46cacde0","conta":"conta1","tipo":"PIX","destino":"chave",
                     "valor":"100.00","data":"%s","frequencia":"MENSAL","quantidade":2,"diaUtilAnterior":false}
                    """
                        .formatted(data)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.identificador").value("1"));
    verify(series).incluir(argThat(a -> a.getCliente().equals("cliente1")));
    verify(ocorrencias, times(2)).incluir(any());
  }

  @Test
  void detalhePreservaDinheiroComoTextoHistoricoEAutorizacoes() throws Exception {
    var id = new AgendamentoIdentificador("1");
    var oid = new OcorrenciaExecucaoIdentificador("1");
    var data = LocalDate.of(2026, 12, 1);
    when(series.buscarPorIdentificador(id)).thenReturn(serie("cliente1"));
    when(consultas.ocorrenciasDaSerie(id))
        .thenReturn(
            List.of(
                AgendamentoProjecao.Ocorrencia.de(
                    new OcorrenciaExecucao(
                        Optional.of(oid),
                        id,
                        1,
                        UUID.randomUUID().toString(),
                        data,
                        data,
                        new DadosPagamento(
                            TipoPagamento.PIX, "destino", new BigDecimal("999999999999999.99")),
                        SituacaoOcorrencia.PENDENTE,
                        List.of(),
                        data.atStartOfDay(OcorrenciaExecucao.FUSO).toInstant(),
                        Optional.empty(),
                        false))));
    mvc(dominio(true))
        .perform(get("/backend/agendamentos/agendamento/1/visualizacao"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.ocorrencias[0].valor").value("999999999999999.99"))
        .andExpect(jsonPath("$.ocorrencias[0].execucao").value("2026-12-01"))
        .andExpect(jsonPath("$.autorizacoes.programar").value(true))
        .andExpect(jsonPath("$.autorizacoes.excluir").value(false));
  }

  @Test
  void terceiroNaoConsultaOcorrencias() throws Exception {
    when(series.buscarPorIdentificador(new AgendamentoIdentificador("1")))
        .thenReturn(serie("outro"));
    mvc(dominio(true))
        .perform(get("/backend/agendamentos/agendamento/1/visualizacao"))
        .andExpect(status().isNotFound());
    verifyNoInteractions(ocorrencias);
  }

  @Test
  void exclusaoGenericaD5NaoApagaHistorico() throws Exception {
    when(series.buscarPorIdentificador(new AgendamentoIdentificador("1")))
        .thenReturn(serie("cliente1"));
    mvc(dominio(true))
        .perform(post("/backend/agendamentos/agendamento/1/excluir"))
        .andExpect(status().isForbidden());
    verify(series, never()).excluir(any());
    verifyNoInteractions(ocorrencias);
  }

  @Test
  void pesquisaHerdadaD5UsaIdentidadeDoServidor() throws Exception {
    when(consultas.pesquisar(any()))
        .thenReturn(
            new ConsultaResultado<>(
                List.of(
                    new AgendamentoProjecao(
                        "1", "conta1", "MENSAL", LocalDate.of(2026, 12, 1), false)),
                1));
    mvc(dominio(true))
        .perform(
            get(
                "/backend/agendamentos/agendamento/pesquisa?indicePagina=2&tamanhoPagina=20&cliente=terceiro"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.resultado.total").value(1))
        .andExpect(jsonPath("$.resultado.projecoes[0].identificador").value("1"));
    var captor = ArgumentCaptor.forClass(AgendamentoConsulta.class);
    verify(consultas).pesquisar(captor.capture());
    assertEquals("cliente1", captor.getValue().cliente());
    assertEquals(2, captor.getValue().getIndicePagina());
  }
}
