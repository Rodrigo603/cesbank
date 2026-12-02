package br.com.cesbank.cesbank.infraestrutura.favoritos.favorito;

import br.com.cesbank.cesbank.dominio.favoritos.favorito.*;
import br.com.cesbank.cesbank.dominio.favoritos.favorito.spi.IFavoritoRepositorio;
import dev.sauloaraujo.d5.framework.dominio.AgregadoInexistenteExcecao;
import dev.sauloaraujo.d5.framework.infraestrutura.AgregadoRepositorioAbstrato;
import jakarta.persistence.*;
import java.util.*;

public final class FavoritoRepositorio
    extends AgregadoRepositorioAbstrato<FavoritoIdentificador, Favorito, Long, FavoritoJpa>
    implements IFavoritoRepositorio {
  private final IFavoritoRepositorioJpa jpa;
  private final EntityManager em;

  public FavoritoRepositorio(IFavoritoRepositorioJpa jpa, EntityManager em) {
    super(jpa, FavoritoServico.IDENTIFICADOR_INEXISTENTE_MODELO);
    this.jpa = Objects.requireNonNull(jpa);
    this.em = Objects.requireNonNull(em);
  }

  @Override
  protected FavoritoJpa paraJpa(Favorito f) {
    var j = FavoritoJpa.de(Objects.requireNonNull(f));
    f.getIdentificador()
        .ifPresent(
            id ->
                j.definirVersao(jpa.findById(paraIdentificadorJpa(id)).orElseThrow().getVersao()));
    return j;
  }

  @Override
  protected Favorito paraAgregado(FavoritoJpa j) {
    return Objects.requireNonNull(j).paraDominio();
  }

  @Override
  protected Long paraIdentificadorJpa(FavoritoIdentificador id) {
    try {
      return Long.valueOf(Objects.requireNonNull(id).toString());
    } catch (NumberFormatException erro) {
      throw new AgregadoInexistenteExcecao("Favorito inexistente");
    }
  }

  @Override
  public boolean existePorIdentificador(FavoritoIdentificador id) {
    try {
      return super.existePorIdentificador(id);
    } catch (AgregadoInexistenteExcecao erro) {
      return false;
    }
  }

  @Override
  public boolean existePorApelido(
      String cliente, String apelido, Optional<FavoritoIdentificador> ignorado) {
    Objects.requireNonNull(cliente);
    Objects.requireNonNull(apelido);
    Objects.requireNonNull(ignorado);
    return jpa.existePorApelido(
        cliente, apelido, ignorado.map(this::paraIdentificadorJpa).orElse(null));
  }

  @Override
  public boolean existePorDestino(
      String cliente, String destino, Optional<FavoritoIdentificador> ignorado) {
    Objects.requireNonNull(cliente);
    Objects.requireNonNull(destino);
    Objects.requireNonNull(ignorado);
    return jpa.existePorDestino(
        cliente, destino, ignorado.map(this::paraIdentificadorJpa).orElse(null));
  }

  @Override
  public void bloquear(FavoritoIdentificador id) {
    var entidade = jpa.findById(paraIdentificadorJpa(id)).orElseThrow();
    em.refresh(entidade, LockModeType.PESSIMISTIC_WRITE);
  }
}
