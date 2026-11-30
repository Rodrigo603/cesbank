package br.com.cesbank.cesbank.dominio.favoritos.favorito;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import br.com.cesbank.cesbank.dominio.favoritos.favorito.spi.*;
import dev.sauloaraujo.d5.framework.dominio.spi.*;
import java.time.Instant;
import java.util.*;
import org.junit.jupiter.api.Test;

class FavoritoServicoTest {
  static class Cenario {
    IFavoritoRepositorio repo = mock(IFavoritoRepositorio.class);
    ISegurancaServico seguranca = mock(ISegurancaServico.class);
    IDestinoFavoritoConsulta destinos = mock(IDestinoFavoritoConsulta.class);
    IResultadoUsoFavoritoConsulta resultados = mock(IResultadoUsoFavoritoConsulta.class);
    Instant agora = Instant.parse("2026-12-01T12:00:00Z");
    FavoritoIdentificador id = new FavoritoIdentificador("1");
    DestinoFavorito entrada = DestinoFavorito.pix("EMAIL", "joao@exemplo.com");
    DestinoValidado validado = new DestinoValidado(entrada, "conta-destino", Optional.of("João"));
    Favorito salvo;
    FavoritoServico servico;

    Cenario() {
      when(seguranca.possuiAutorizacao(anyString())).thenReturn(true);
      when(destinos.validar(entrada)).thenReturn(validado);
      when(destinos.revalidar(entrada)).thenReturn(validado);
      when(repo.incluir(any()))
          .thenAnswer(
              i -> {
                Favorito f = i.getArgument(0);
                salvo =
                    new Favorito(
                        Optional.of(id),
                        f.getCliente(),
                        f.getApelido(),
                        f.getDestino(),
                        f.getValidadoEm(),
                        false,
                        false);
                when(repo.buscarPorIdentificador(id)).thenAnswer(x -> salvo);
                return salvo;
              });
      servico =
          new FavoritoServico(
              seguranca,
              repo,
              Optional.of(() -> "cliente1"),
              Optional.of(destinos),
              Optional.of(resultados));
    }

    Favorito cadastrar() {
      return servico.cadastrar(new PedidoFavorito("João", entrada), agora);
    }

    void resultado(DestinoFavorito destino, Instant instante, boolean inexistente) {
      when(resultados.ultimoResultado("t1"))
          .thenReturn(new ResultadoUsoFavorito("cliente1", id, destino, instante, inexistente));
      servico.registrarResultadoUso("t1");
    }
  }

  @Test
  void dadosBancariosSaoCompletosESemMisturarPix() {
    var d =
        new DestinoFavorito(
            TipoDestinoFavorito.CONTA,
            Optional.empty(),
            Optional.empty(),
            Optional.of("123"),
            Optional.of("0001"),
            Optional.of("00123-4"),
            Optional.of("documento"));
    assertEquals("0001", d.agencia().orElseThrow());
    assertThrows(
        IllegalArgumentException.class,
        () ->
            new DestinoFavorito(
                TipoDestinoFavorito.CONTA,
                Optional.empty(),
                Optional.empty(),
                Optional.of("123"),
                Optional.empty(),
                Optional.of("1"),
                Optional.of("doc")));
    assertThrows(
        IllegalArgumentException.class,
        () ->
            new DestinoFavorito(
                TipoDestinoFavorito.PIX,
                Optional.of("EMAIL"),
                Optional.of("chave"),
                Optional.of("banco"),
                Optional.empty(),
                Optional.empty(),
                Optional.empty()));
    assertThrows(
        IllegalArgumentException.class,
        () ->
            new DestinoValidado(
                DestinoFavorito.pix("EMAIL", "x@y.com"), "conta", Optional.empty()));
  }

  @Test
  void terceiroNaoPodeConsultarEditarOuRemover() {
    var c = new Cenario();
    c.cadastrar();
    var terceiro =
        new FavoritoServico(
            c.seguranca,
            c.repo,
            Optional.of(() -> "terceiro"),
            Optional.of(c.destinos),
            Optional.of(c.resultados));
    assertThrows(NoSuchElementException.class, () -> terceiro.buscar(c.id));
    assertThrows(NoSuchElementException.class, () -> terceiro.remover(c.id));
    assertThrows(
        NoSuchElementException.class,
        () -> terceiro.editar(c.id, new PedidoFavorito("Outro", c.entrada), c.agora));
    verify(c.repo, never()).bloquear(any());
  }

  @Test
  void crudGenericoNaoPermiteEstadoOuExclusaoFisica() {
    var c = new Cenario();
    var f = c.cadastrar();
    assertThrows(NaoAutorizadoExcecao.class, () -> c.servico.incluir(f));
    assertThrows(NaoAutorizadoExcecao.class, () -> c.servico.alterar(f));
    assertThrows(NaoAutorizadoExcecao.class, () -> c.servico.excluir(c.id));
    verify(c.repo, never()).excluir(any());
  }

  @Test
  void mudarSomenteApelidoNaoRevalidaFavoritoInvalido() {
    var c = new Cenario();
    var f = c.cadastrar();
    f.invalidar();
    c.servico.editar(c.id, new PedidoFavorito("Novo apelido", c.entrada), c.agora.plusSeconds(10));
    assertTrue(f.isInvalido());
    assertEquals("Novo apelido", f.getApelido());
    verify(c.destinos, times(1)).validar(any());
    verify(c.repo).existePorApelido("cliente1", "novo apelido", Optional.of(c.id));
    var novo = DestinoFavorito.pix("EMAIL", "novo@exemplo.com");
    when(c.destinos.revalidar(novo))
        .thenReturn(new DestinoValidado(novo, "outra-conta", Optional.of("Novo titular")));
    c.servico.editar(c.id, new PedidoFavorito("Novo apelido", novo), c.agora.plusSeconds(20));
    assertFalse(f.isInvalido());
    verify(c.destinos).revalidar(novo);
  }

  @Test
  void retornoAntigoNaoInvalidaDestinoEditadoOuRevalidado() {
    var c = new Cenario();
    var f = c.cadastrar();
    c.servico.revalidar(c.id, c.agora.plusSeconds(20));
    c.resultado(c.entrada, c.agora.plusSeconds(10), true);
    assertFalse(f.isInvalido());
    c.resultado(DestinoFavorito.pix("EMAIL", "outro@exemplo.com"), c.agora.plusSeconds(30), true);
    assertFalse(f.isInvalido());
    c.resultado(c.entrada, c.agora.plusSeconds(30), false);
    assertFalse(f.isInvalido());
  }

  @Test
  void revalidacaoInexistentePersisteInvalidadeMasIndisponibilidadeNaoInvalida() {
    var c = new Cenario();
    var f = c.cadastrar();
    when(c.destinos.revalidar(c.entrada))
        .thenThrow(new IllegalStateException("Serviço indisponível"));
    assertThrows(
        IllegalStateException.class, () -> c.servico.revalidar(c.id, c.agora.plusSeconds(1)));
    assertFalse(f.isInvalido());
    doThrow(new DestinoFavoritoInexistenteExcecao()).when(c.destinos).revalidar(c.entrada);
    assertFalse(c.servico.revalidar(c.id, c.agora.plusSeconds(2)));
    assertTrue(f.isInvalido());
    verify(c.repo).alterar(f);
  }

  @Test
  void dependenciaAusenteNaoFabricaClienteOuDestino() {
    var c = new Cenario();
    var s =
        new FavoritoServico(
            c.seguranca, c.repo, Optional.empty(), Optional.empty(), Optional.empty());
    assertThrows(
        IllegalStateException.class,
        () -> s.cadastrar(new PedidoFavorito("João", c.entrada), c.agora));
    verifyNoInteractions(c.repo, c.destinos);
  }
}
