package br.com.cesbank.cesbank.dominio.favoritos.favorito;

import br.com.cesbank.cesbank.dominio.Autorizacao;
import br.com.cesbank.cesbank.dominio.favoritos.favorito.spi.*;
import dev.sauloaraujo.d5.framework.dominio.impl.AgregadoServicoAbstrato;
import dev.sauloaraujo.d5.framework.dominio.spi.ISegurancaServico;
import java.time.Instant;
import java.util.*;
import org.apache.commons.lang3.Validate;

public final class FavoritoServico
    extends AgregadoServicoAbstrato<FavoritoIdentificador, Favorito, FavoritoAutorizacoes> {
  public static final String IDENTIFICADOR_INEXISTENTE_MODELO = "Favorito inexistente: %s";
  private final IFavoritoRepositorio favoritos;
  private final Optional<IClienteFavoritoConsulta> identidade;
  private final Optional<IDestinoFavoritoConsulta> destinos;
  private final Optional<IResultadoUsoFavoritoConsulta> resultados;

  public FavoritoServico(
      ISegurancaServico seguranca,
      IFavoritoRepositorio favoritos,
      Optional<IClienteFavoritoConsulta> identidade,
      Optional<IDestinoFavoritoConsulta> destinos,
      Optional<IResultadoUsoFavoritoConsulta> resultados) {
    super(seguranca, favoritos, "Favorito existente: %s", IDENTIFICADOR_INEXISTENTE_MODELO);
    this.favoritos = Objects.requireNonNull(favoritos);
    this.identidade = Objects.requireNonNull(identidade);
    this.destinos = Objects.requireNonNull(destinos);
    this.resultados = Objects.requireNonNull(resultados);
  }

  public String clienteAutenticado() {
    return Validate.notBlank(
        identidade
            .orElseThrow(
                () ->
                    new IllegalStateException(
                        "Integração pendente: associação usuário/cliente de favoritos"))
            .clienteAutenticado(),
        "Cliente autenticado obrigatório");
  }

  private IDestinoFavoritoConsulta destinos() {
    return destinos.orElseThrow(
        () -> new IllegalStateException("Integração pendente: consulta de destino Pix/conta"));
  }

  @Override
  public FavoritoAutorizacoes criarAutorizacoes(Optional<FavoritoIdentificador> id) {
    Objects.requireNonNull(id);
    boolean permitido =
        getSegurancaServico().possuiAutorizacao(Autorizacao.USUARIO.name())
            || getSegurancaServico().possuiAutorizacao(Autorizacao.ADMINISTRADOR.name());
    if (permitido && id.isPresent()) {
      var f = favoritos.buscarPorIdentificador(id.orElseThrow());
      if (!f.getCliente().equals(clienteAutenticado()) || f.isRemovido())
        throw new NoSuchElementException("Favorito inexistente");
    }
    return new FavoritoAutorizacoes(permitido);
  }

  private void validarUnicidade(
      String cliente,
      String apelido,
      DestinoValidado destino,
      Optional<FavoritoIdentificador> ignorado) {
    Validate.validState(
        !favoritos.existePorApelido(cliente, Favorito.normalizarApelido(apelido), ignorado),
        "Apelido já cadastrado");
    Validate.validState(
        !favoritos.existePorDestino(cliente, destino.identificadorDestino(), ignorado),
        "Destino já cadastrado");
  }

  private Favorito bloquearProprio(FavoritoIdentificador id) {
    buscar(id);
    favoritos.bloquear(id);
    return buscar(id);
  }

  public Favorito cadastrar(PedidoFavorito pedido, Instant instante) {
    Objects.requireNonNull(pedido);
    Objects.requireNonNull(instante);

    validarAutorizacao(Optional.empty(), FavoritoAutorizacoes::getCadastrar);
    var cliente = clienteAutenticado();
    var destino = destinos().validar(pedido.destino());
    validarUnicidade(cliente, pedido.apelido(), destino, Optional.empty());

    return favoritos.incluir(
        new Favorito(Optional.empty(), cliente, pedido.apelido(), destino, instante, false, false));
  }

  public void editar(FavoritoIdentificador id, PedidoFavorito pedido, Instant instante) {
    Objects.requireNonNull(pedido);
    Objects.requireNonNull(instante);

    validarAutorizacao(Optional.of(id), FavoritoAutorizacoes::getEditar);
    var f = bloquearProprio(id);
    boolean mudou = !f.getDestino().destino().equals(pedido.destino());
    var destino =
        mudou
            ? (f.isInvalido()
                ? destinos().revalidar(pedido.destino())
                : destinos().validar(pedido.destino()))
            : f.getDestino();
    validarUnicidade(f.getCliente(), pedido.apelido(), destino, Optional.of(id));

    f.editarApelido(pedido.apelido());
    if (mudou) f.revalidar(destino, instante);

    favoritos.alterar(f);
  }

  public void remover(FavoritoIdentificador id) {
    validarAutorizacao(Optional.of(id), FavoritoAutorizacoes::getRemover);
    var f = bloquearProprio(id);
    f.remover();
    favoritos.alterar(f);
  }

  public boolean revalidar(FavoritoIdentificador id, Instant instante) {
    Objects.requireNonNull(instante);
    validarAutorizacao(Optional.of(id), FavoritoAutorizacoes::getRevalidar);
    var f = bloquearProprio(id);

    DestinoValidado destino;
    try {
      destino = destinos().revalidar(f.getDestino().destino());
    } catch (DestinoFavoritoInexistenteExcecao erro) {
      f.invalidar();
      favoritos.alterar(f);
      return false;
    }

    validarUnicidade(f.getCliente(), f.getApelido(), destino, Optional.of(id));
    f.revalidar(destino, instante);

    favoritos.alterar(f);
    return true;
  }

  /** Consumir dentro da transação da transferência para serializar uso, remoção e revalidação. */
  public DestinoValidado paraUso(FavoritoIdentificador id) {
    return bloquearProprio(id).paraUso();
  }

  /** Entrada interna para o módulo de transferências; não é uma ação HTTP do cliente. */
  public void registrarResultadoUso(String transacao) {
    Validate.notBlank(transacao, "Transação obrigatória");
    var resultado =
        resultados
            .orElseThrow(
                () ->
                    new IllegalStateException("Integração pendente: resultado do uso de favorito"))
            .ultimoResultado(transacao);
    registrarResultadoInterno(resultado);
  }

  /** Somente para orquestração interna que obteve o resultado no servidor; sem rota HTTP. */
  public void registrarResultadoInterno(ResultadoUsoFavorito resultado) {
    Objects.requireNonNull(resultado);

    var id = resultado.favorito();
    favoritos.bloquear(id);
    var f = favoritos.buscarPorIdentificador(id);
    if (!f.getCliente().equals(resultado.cliente()))
      throw new NoSuchElementException("Favorito inexistente");

    if (!f.isRemovido()
        && resultado.destinoInexistente()
        && resultado.destinoUsado().equals(f.getDestino().destino())
        && !resultado.instante().isBefore(f.getValidadoEm())) {
      f.invalidar();
      favoritos.alterar(f);
    }
  }
}
