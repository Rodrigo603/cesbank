package br.com.cesbank.cesbank.infraestrutura.chavespix.vinculochavepix;

import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.*;

public interface IVinculoChavePixRepositorioJpa extends JpaRepository<VinculoChavePixJpa, Long> {
  @Override
  @EntityGraph(attributePaths = "auditoria")
  Optional<VinculoChavePixJpa> findById(Long id);

  boolean existsByIdentidadeVigente(String identidadeVigente);
  java.util.Optional<VinculoChavePixJpa> findByIdentidadeVigente(String identidadeVigente);
  int countByContaAndSituacao(String conta, String situacao);

  @EntityGraph(attributePaths = "auditoria")
  List<VinculoChavePixJpa> findByClienteAndContaOrderByCriadoEmDesc(String cliente, String conta);

  @Query(
      "select new br.com.cesbank.cesbank.aplicacao.chavespix.vinculochavepix.VinculoChavePixProjecao"
          + "(v.identificador,v.tipoChave,v.valorChave,v.situacao,v.criadoEm,v.ativadoEm,v.excluidoEm,v.motivoCadastro,v.motivoExclusao)"
          + " from VinculoChavePixJpa v where v.cliente=:cliente"
          + " and (:conta is null or v.conta=:conta)"
          + " and (:situacao is null or (:situacao='VIGENTES' and v.situacao<>'EXCLUIDA')"
          + " or v.situacao=:situacao)")
  Page<br.com.cesbank.cesbank.aplicacao.chavespix.vinculochavepix.VinculoChavePixProjecao> pesquisar(
      @Param("cliente") String cliente,
      @Param("conta") @org.jspecify.annotations.Nullable String conta,
      @Param("situacao") @org.jspecify.annotations.Nullable String situacao,
      Pageable pageable);
}
