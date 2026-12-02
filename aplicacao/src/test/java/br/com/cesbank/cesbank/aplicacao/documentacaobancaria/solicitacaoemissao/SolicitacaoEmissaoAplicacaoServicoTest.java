package br.com.cesbank.cesbank.aplicacao.documentacaobancaria.solicitacaoemissao;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import br.com.cesbank.cesbank.aplicacao.documentacaobancaria.solicitacaoemissao.spi.ISolicitacaoEmissaoAplicacaoRepositorio;
import br.com.cesbank.cesbank.dominio.documentacaobancaria.solicitacaoemissao.*;
import dev.sauloaraujo.d5.framework.dominio.spi.NaoAutorizadoExcecao;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class SolicitacaoEmissaoAplicacaoServicoTest {
  @Test
  void pesquisaForcaClienteAutenticado() {
    var repo = mock(ISolicitacaoEmissaoAplicacaoRepositorio.class);
    var dominio = mock(SolicitacaoEmissaoServico.class);
    when(dominio.clienteAutenticado()).thenReturn("cliente1");
    when(dominio.criarAutorizacoes(Optional.empty()))
        .thenReturn(new SolicitacaoEmissaoAutorizacoes(true));
    new SolicitacaoEmissaoAplicacaoServico(repo, dominio)
        .pesquisar(
            new SolicitacaoEmissaoConsulta(
                    Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty())
                .paraCliente("forjado"));
    verify(repo).pesquisar(argThat(c -> c.cliente().equals("cliente1")));
  }

  @Test
  void semPapelNaoConsultaHistorico() {
    var repo = mock(ISolicitacaoEmissaoAplicacaoRepositorio.class);
    var dominio = mock(SolicitacaoEmissaoServico.class);
    when(dominio.clienteAutenticado()).thenReturn("cliente1");
    when(dominio.criarAutorizacoes(Optional.empty()))
        .thenReturn(new SolicitacaoEmissaoAutorizacoes(false));
    assertThrows(
        NaoAutorizadoExcecao.class,
        () ->
            new SolicitacaoEmissaoAplicacaoServico(repo, dominio)
                .pesquisar(
                    new SolicitacaoEmissaoConsulta(
                        Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty())));
    verifyNoInteractions(repo);
  }
}
