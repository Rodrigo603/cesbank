package br.com.cesbank.cesbank.infraestrutura.credito.contratoemprestimo;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.spi.IClienteOperacoesConsulta;
import org.junit.jupiter.api.Test;

class ClienteCreditoSessaoConsultaTest {
  @Test
  void usaAIdentidadeOperacionalSemInventarIdentificadorCadastral() {
    var operacoes = mock(IClienteOperacoesConsulta.class);
    when(operacoes.clienteAutenticado()).thenReturn("cliente.login");
    var consulta = new ClienteCreditoSessaoConsulta(operacoes);
    assertEquals("cliente.login", consulta.clienteAutenticado());
    verify(operacoes).clienteAutenticado();
  }

  @Test
  void consultaASessaoAtualEmCadaChamada() {
    var operacoes = mock(IClienteOperacoesConsulta.class);
    when(operacoes.clienteAutenticado()).thenReturn("primeiro", "segundo");
    var consulta = new ClienteCreditoSessaoConsulta(operacoes);
    assertEquals("primeiro", consulta.clienteAutenticado());
    assertEquals("segundo", consulta.clienteAutenticado());
  }

  @Test
  void naoSubstituiFalhaDaIdentidadePorClientePadrao() {
    var operacoes = mock(IClienteOperacoesConsulta.class);
    var falha = new IllegalStateException("Sessão indisponível");
    when(operacoes.clienteAutenticado()).thenThrow(falha);
    assertSame(
        falha,
        assertThrows(
            IllegalStateException.class,
            () -> new ClienteCreditoSessaoConsulta(operacoes).clienteAutenticado()));
  }

  @Test
  void rejeitaIdentidadeEmBrancoEDependenciaNula() {
    var operacoes = mock(IClienteOperacoesConsulta.class);
    when(operacoes.clienteAutenticado()).thenReturn(" ");
    assertThrows(
        IllegalArgumentException.class,
        () -> new ClienteCreditoSessaoConsulta(operacoes).clienteAutenticado());
    assertThrows(NullPointerException.class, () -> new ClienteCreditoSessaoConsulta(null));
  }
}
