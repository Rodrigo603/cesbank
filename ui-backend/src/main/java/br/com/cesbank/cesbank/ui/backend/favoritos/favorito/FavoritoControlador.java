package br.com.cesbank.cesbank.ui.backend.favoritos.favorito;

import br.com.cesbank.cesbank.aplicacao.favoritos.favorito.*;
import br.com.cesbank.cesbank.dominio.favoritos.favorito.*;
import dev.sauloaraujo.d5.framework.ui.*;
import java.time.Instant;
import java.util.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(Backend.PREFIXO + "favoritos/favorito")
public class FavoritoControlador
    extends AgregadoControladorAbstrato<
        FavoritoIdentificador, Favorito, FavoritoAutorizacoes, FavoritoProjecao, FavoritoConsulta> {
  private final FavoritoServico dominio;

  public FavoritoControlador(FavoritoServico dominio, FavoritoAplicacaoServico aplicacao) {
    super(dominio, aplicacao);
    this.dominio = Objects.requireNonNull(dominio);
  }

  @GetMapping("autorizacoes")
  public FavoritoAutorizacoes autorizacoes() {
    return dominio.criarAutorizacoes(Optional.empty());
  }

  @Override
  @GetMapping("inclusao")
  public Object inclusao() {
    var autorizacoes = dominio.criarAutorizacoes(Optional.empty());
    if (!autorizacoes.getCadastrar())
      throw new dev.sauloaraujo.d5.framework.dominio.spi.NaoAutorizadoExcecao(
          "Ação não autorizada");
    dominio.clienteAutenticado();
    return Map.of(
        "tipos",
        TipoDestinoFavorito.values(),
        "tiposChave",
        List.of("CPF", "CNPJ", "EMAIL", "TELEFONE", "ALEATORIA"),
        "autorizacoes",
        autorizacoes);
  }

  @PostMapping("cadastrar")
  public Map<String, String> cadastrar(@RequestBody PedidoFavorito pedido) {
    var f = dominio.cadastrar(pedido, Instant.now());
    return Map.of("identificador", f.getIdentificador().orElseThrow().toString());
  }

  @PostMapping("{identificador}/editar")
  public void editar(
      @PathVariable FavoritoIdentificador identificador, @RequestBody PedidoFavorito pedido) {
    dominio.editar(identificador, pedido, Instant.now());
  }

  @PostMapping("{identificador}/remover")
  public void remover(@PathVariable FavoritoIdentificador identificador) {
    dominio.remover(identificador);
  }

  @PostMapping("{identificador}/revalidar")
  public Map<String, Boolean> revalidar(@PathVariable FavoritoIdentificador identificador) {
    return Map.of("invalido", !dominio.revalidar(identificador, Instant.now()));
  }
}
