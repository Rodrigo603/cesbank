package br.com.cesbank.cesbank.ui.backend.favoritos.favorito;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import br.com.cesbank.cesbank.aplicacao.favoritos.favorito.*;
import br.com.cesbank.cesbank.aplicacao.favoritos.favorito.spi.*;
import br.com.cesbank.cesbank.dominio.favoritos.favorito.*;
import br.com.cesbank.cesbank.dominio.favoritos.favorito.spi.*;
import dev.sauloaraujo.d5.framework.aplicacao.impl.ConsultaResultado;
import dev.sauloaraujo.d5.framework.dominio.spi.ISegurancaServico;
import java.time.Instant;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class FavoritoControladorTest {
  IFavoritoRepositorio repo = mock(IFavoritoRepositorio.class);
  IFavoritoAplicacaoRepositorio consultas = mock(IFavoritoAplicacaoRepositorio.class);
  IDestinoFavoritoConsulta destinos = mock(IDestinoFavoritoConsulta.class);
  ISegurancaServico seguranca = mock(ISegurancaServico.class);
  FavoritoIdentificador id = new FavoritoIdentificador("1");
  DestinoFavorito entrada = DestinoFavorito.pix("EMAIL", "joao@exemplo.com");
  DestinoValidado destino = new DestinoValidado(entrada, "conta1", Optional.of("João"));
  String pedido =
      """
      {"apelido":"João","cliente":"forjado","invalido":false,"removido":false,
       "destino":{"tipo":"PIX","tipoChave":"EMAIL","chave":"joao@exemplo.com"}}
      """;

  Favorito favorito(String cliente) {
    return new Favorito(Optional.of(id), cliente, "João", destino, Instant.now(), false, false);
  }

  MockMvc mvc(boolean identidade) {
    when(seguranca.possuiAutorizacao(anyString())).thenReturn(true);
    var dominio =
        new FavoritoServico(
            seguranca,
            repo,
            identidade ? Optional.of(() -> "cliente1") : Optional.empty(),
            Optional.of(destinos),
            Optional.empty());
    return MockMvcBuilders.standaloneSetup(
            new FavoritoControlador(dominio, new FavoritoAplicacaoServico(consultas, dominio)))
        .setControllerAdvice(new FavoritoErroManipulador())
        .build();
  }

  @Test
  void cadastroNaoAceitaClienteForjadoERegistraTitularResolvido() throws Exception {
    when(destinos.validar(entrada)).thenReturn(destino);
    when(repo.incluir(any())).thenReturn(favorito("cliente1"));
    mvc(true)
        .perform(
            post("/backend/favoritos/favorito/cadastrar")
                .contentType("application/json")
                .content(pedido))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.identificador").value("1"));
    verify(repo)
        .incluir(
            argThat(
                f ->
                    f.getCliente().equals("cliente1")
                        && f.getDestino().nomeTitular().equals(Optional.of("João"))));
  }

  @Test
  void pesquisaIgnoraClienteDoNavegadorEUsaRecursoD5() throws Exception {
    when(consultas.pesquisar(any())).thenReturn(new ConsultaResultado<>(List.of(), 0));
    mvc(true)
        .perform(get("/backend/favoritos/favorito/pesquisa?cliente=forjado"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.resultado.total").value(0));
    verify(consultas).pesquisar(argThat(c -> c.cliente().equals("cliente1")));
  }

  @Test
  void remocaoELogica() throws Exception {
    var f = favorito("cliente1");
    when(repo.buscarPorIdentificador(id)).thenReturn(f);
    mvc(true).perform(post("/backend/favoritos/favorito/1/remover")).andExpect(status().isOk());
    assertTrue(f.isRemovido());
    verify(repo).alterar(f);
    verify(repo, never()).excluir(any());
  }

  @Test
  void revalidacaoInexistenteRetornaEstadoEPersisteInvalidade() throws Exception {
    var f = favorito("cliente1");
    when(repo.buscarPorIdentificador(id)).thenReturn(f);
    when(destinos.revalidar(entrada)).thenThrow(new DestinoFavoritoInexistenteExcecao());
    mvc(true)
        .perform(post("/backend/favoritos/favorito/1/revalidar"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.invalido").value(true));
    assertTrue(f.isInvalido());
    verify(repo).alterar(f);
  }

  @Test
  void editarSomenteApelidoNaoAceitaValidadeForjada() throws Exception {
    var f = favorito("cliente1");
    f.invalidar();
    when(repo.buscarPorIdentificador(id)).thenReturn(f);
    mvc(true)
        .perform(
            post("/backend/favoritos/favorito/1/editar")
                .contentType("application/json")
                .content(pedido))
        .andExpect(status().isOk());
    assertTrue(f.isInvalido());
    verifyNoInteractions(destinos);
    mvc(true)
        .perform(get("/backend/favoritos/favorito/1/alteracao"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.agregado.destino.destino.chave").value("joao@exemplo.com"))
        .andExpect(jsonPath("$.agregado.invalido").value(true))
        .andExpect(jsonPath("$.autorizacoes.editar").value(true))
        .andExpect(jsonPath("$.autorizacoes.excluir").value(false));
  }

  @Test
  void terceiroNaoLeNemModificaFavorito() throws Exception {
    when(repo.buscarPorIdentificador(id)).thenReturn(favorito("terceiro"));
    var m = mvc(true);
    m.perform(get("/backend/favoritos/favorito/1/alteracao")).andExpect(status().isNotFound());
    m.perform(post("/backend/favoritos/favorito/1/remover")).andExpect(status().isNotFound());
    verify(repo, never()).bloquear(any());
  }

  @Test
  void exclusaoGenericaFisicaEProibida() throws Exception {
    when(repo.buscarPorIdentificador(id)).thenReturn(favorito("cliente1"));
    mvc(true)
        .perform(post("/backend/favoritos/favorito/1/excluir"))
        .andExpect(status().isForbidden());
    verify(repo, never()).excluir(any());
  }

  @Test
  void integracaoAusenteInforma503() throws Exception {
    mvc(false)
        .perform(get("/backend/favoritos/favorito/inclusao"))
        .andExpect(status().isServiceUnavailable())
        .andExpect(jsonPath("$.codigo").value("IntegracaoPendente"));
  }
}
