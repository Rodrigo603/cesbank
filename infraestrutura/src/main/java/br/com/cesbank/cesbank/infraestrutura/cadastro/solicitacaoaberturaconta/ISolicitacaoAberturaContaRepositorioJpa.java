package br.com.cesbank.cesbank.infraestrutura.cadastro.solicitacaoaberturaconta;

import java.util.*;
import org.springframework.data.jpa.repository.*;

public interface ISolicitacaoAberturaContaRepositorioJpa
    extends JpaRepository<SolicitacaoAberturaContaJpa, Long> {
  @Override
  @EntityGraph(attributePaths = {"contatos", "documentos", "cpfsCotitulares", "aceitesCotitulares"})
  Optional<SolicitacaoAberturaContaJpa> findById(Long id);

  @EntityGraph(attributePaths = {"contatos", "documentos", "cpfsCotitulares", "aceitesCotitulares"})
  @Query(
      "select distinct s from SolicitacaoAberturaContaJpa s left join s.cpfsCotitulares c where"
          + " s.cpf=:cpf or c=:cpf")
  java.util.List<SolicitacaoAberturaContaJpa> doTitular(String cpf);

  @Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
  @Query("select s from SolicitacaoAberturaContaJpa s where s.identificador=:id")
  Optional<SolicitacaoAberturaContaJpa> bloquear(Long id);

  boolean existsByRequisicao(String requisicao);

  @EntityGraph(attributePaths = {"contatos", "documentos", "cpfsCotitulares", "aceitesCotitulares"})
  Optional<SolicitacaoAberturaContaJpa> findByRequisicao(String requisicao);
}
