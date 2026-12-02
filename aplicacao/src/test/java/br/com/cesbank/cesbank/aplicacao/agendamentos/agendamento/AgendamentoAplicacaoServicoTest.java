package br.com.cesbank.cesbank.aplicacao.agendamentos.agendamento;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import br.com.cesbank.cesbank.aplicacao.agendamentos.agendamento.spi.*;
import br.com.cesbank.cesbank.dominio.agendamentos.agendamento.*;
import dev.sauloaraujo.d5.framework.aplicacao.impl.ConsultaResultado;
import dev.sauloaraujo.d5.framework.dominio.spi.NaoAutorizadoExcecao;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class AgendamentoAplicacaoServicoTest {
  @Test
  void consultaD5UsaSomenteClienteAutenticado() {
    var repositorio = mock(IAgendamentoAplicacaoRepositorio.class);
    var dominio = mock(AgendamentoServico.class);
    when(dominio.clienteAutenticado()).thenReturn("cliente1");
    when(dominio.criarAutorizacoes(Optional.empty())).thenReturn(new AgendamentoAutorizacoes(true));
    when(repositorio.pesquisar(any())).thenReturn(new ConsultaResultado<>(List.of(), 0));
    var servico = new AgendamentoAplicacaoServico(repositorio, dominio);
    servico.pesquisar(AgendamentoConsulta.doCliente("terceiro", 2, 20));
    var captor = ArgumentCaptor.forClass(AgendamentoConsulta.class);
    verify(repositorio).pesquisar(captor.capture());
    assertEquals("cliente1", captor.getValue().cliente());
    assertEquals(2, captor.getValue().getIndicePagina());
    assertEquals(20, captor.getValue().getTamanhoPagina());
    assertTrue(captor.getValue().isDescendente());
  }

  @Test
  void consultaSemPapelNaoAcessaRepositorio() {
    var repositorio = mock(IAgendamentoAplicacaoRepositorio.class);
    var dominio = mock(AgendamentoServico.class);
    when(dominio.clienteAutenticado()).thenReturn("cliente1");
    when(dominio.criarAutorizacoes(Optional.empty()))
        .thenReturn(new AgendamentoAutorizacoes(false));
    assertThrows(
        NaoAutorizadoExcecao.class,
        () ->
            new AgendamentoAplicacaoServico(repositorio, dominio)
                .pesquisar(AgendamentoConsulta.doCliente("cliente1", 0, 20)));
    verifyNoInteractions(repositorio);
  }
}
