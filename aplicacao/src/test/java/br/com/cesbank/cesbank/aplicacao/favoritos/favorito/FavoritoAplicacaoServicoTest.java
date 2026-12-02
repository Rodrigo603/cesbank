package br.com.cesbank.cesbank.aplicacao.favoritos.favorito;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import br.com.cesbank.cesbank.aplicacao.favoritos.favorito.spi.IFavoritoAplicacaoRepositorio;
import br.com.cesbank.cesbank.dominio.favoritos.favorito.*;
import dev.sauloaraujo.d5.framework.dominio.spi.NaoAutorizadoExcecao;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class FavoritoAplicacaoServicoTest {
  @Test
  void pesquisaImpoeClienteAutenticado() {
    var repo = mock(IFavoritoAplicacaoRepositorio.class);
    var dominio = mock(FavoritoServico.class);
    when(dominio.clienteAutenticado()).thenReturn("cliente1");
    when(dominio.criarAutorizacoes(Optional.empty())).thenReturn(new FavoritoAutorizacoes(true));
    new FavoritoAplicacaoServico(repo, dominio)
        .pesquisar(
            new FavoritoConsulta(
                    Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty())
                .paraCliente("forjado"));
    verify(repo).pesquisar(argThat(c -> c.cliente().equals("cliente1")));
  }

  @Test
  void pesquisaSemPapelNaoAcessaRepositorio() {
    var repo = mock(IFavoritoAplicacaoRepositorio.class);
    var dominio = mock(FavoritoServico.class);
    when(dominio.clienteAutenticado()).thenReturn("cliente1");
    when(dominio.criarAutorizacoes(Optional.empty())).thenReturn(new FavoritoAutorizacoes(false));
    assertThrows(
        NaoAutorizadoExcecao.class,
        () ->
            new FavoritoAplicacaoServico(repo, dominio)
                .pesquisar(
                    new FavoritoConsulta(
                        Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty())));
    verifyNoInteractions(repo);
  }
}
