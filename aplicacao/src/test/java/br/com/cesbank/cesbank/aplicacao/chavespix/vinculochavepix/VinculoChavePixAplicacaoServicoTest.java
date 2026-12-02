package br.com.cesbank.cesbank.aplicacao.chavespix.vinculochavepix;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import br.com.cesbank.cesbank.aplicacao.chavespix.vinculochavepix.spi.IVinculoChavePixAplicacaoRepositorio;
import br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix.*;
import dev.sauloaraujo.d5.framework.dominio.spi.NaoAutorizadoExcecao;
import java.util.*;
import org.junit.jupiter.api.Test;

class VinculoChavePixAplicacaoServicoTest {
  @Test
  void pesquisaSempreSubstituiClienteRecebidoPelaSessao() {
    var repositorio = mock(IVinculoChavePixAplicacaoRepositorio.class);
    var dominio = mock(VinculoChavePixServico.class);
    when(dominio.clienteAutenticado()).thenReturn("cliente-autenticado");
    when(dominio.criarAutorizacoes(Optional.empty())).thenReturn(new VinculoChavePixAutorizacoes(true));
    var consulta =
        new VinculoChavePixConsulta(
                Optional.of("conta-propria"),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty())
            .paraCliente("cliente-forjado");

    new VinculoChavePixAplicacaoServico(repositorio, dominio).pesquisar(consulta);

    verify(repositorio).pesquisar(argThat(c -> c.cliente().equals("cliente-autenticado")));
  }

  @Test
  void naoPesquisaSemAutorizacao() {
    var repositorio = mock(IVinculoChavePixAplicacaoRepositorio.class);
    var dominio = mock(VinculoChavePixServico.class);
    when(dominio.clienteAutenticado()).thenReturn("cliente1");
    when(dominio.criarAutorizacoes(Optional.empty())).thenReturn(new VinculoChavePixAutorizacoes(false));
    var consulta =
        new VinculoChavePixConsulta(
            Optional.of("conta1"),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty());

    assertThrows(
        NaoAutorizadoExcecao.class,
        () -> new VinculoChavePixAplicacaoServico(repositorio, dominio).pesquisar(consulta));
    verifyNoInteractions(repositorio);
  }
}