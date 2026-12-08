package br.com.cesbank.cesbank.infraestrutura.favoritos.favorito;

import br.com.cesbank.cesbank.aplicacao.favoritos.favorito.FavoritoProjecao;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;

public interface IFavoritoRepositorioJpa extends JpaRepository<FavoritoJpa, Long> {
  @Query(
      "select new"
          + " br.com.cesbank.cesbank.aplicacao.favoritos.favorito.FavoritoProjecao("
          + "f.identificador,f.apelido,f.tipo,f.tipoChave,f.chave,"
          + "f.agencia,f.conta,f.titular,f.invalido)"
          + " from FavoritoJpa f where f.cliente=:cliente and f.removido=false")
  Page<FavoritoProjecao> pesquisar(String cliente, Pageable pageable);

  @Query(
      "select count(f)>0 from FavoritoJpa f where f.cliente=:cliente and f.apelidoAtivo=:apelido"
          + " and (:ignorado is null or f.identificador<>:ignorado)")
  boolean existePorApelido(String cliente, String apelido, @Nullable Long ignorado);

  @Query(
      "select count(f)>0 from FavoritoJpa f where f.cliente=:cliente and f.destinoAtivo=:destino"
          + " and (:ignorado is null or f.identificador<>:ignorado)")
  boolean existePorDestino(String cliente, String destino, @Nullable Long ignorado);
}
