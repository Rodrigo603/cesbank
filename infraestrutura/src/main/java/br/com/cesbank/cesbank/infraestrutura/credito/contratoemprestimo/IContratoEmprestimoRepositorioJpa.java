package br.com.cesbank.cesbank.infraestrutura.credito.contratoemprestimo;

import java.util.*;
import org.springframework.data.jpa.repository.*;

public interface IContratoEmprestimoRepositorioJpa
    extends JpaRepository<ContratoEmprestimoJpa, Long> {
  @Override
  @EntityGraph(attributePaths = {"parcelas", "historico", "comandosProcessados"})
  Optional<ContratoEmprestimoJpa> findById(Long id);

  @EntityGraph(attributePaths = {"parcelas", "historico", "comandosProcessados"})
  List<ContratoEmprestimoJpa> findByClienteAndSituacaoIn(String cliente, List<String> situacoes);

  @EntityGraph(attributePaths = {"parcelas", "historico", "comandosProcessados"})
  List<ContratoEmprestimoJpa> findBySituacaoInAndProximoVencimentoLessThanEqual(
      List<String> situacoes, java.time.LocalDate data);

  boolean existsByPropostaIdentificador(Long proposta);

  @EntityGraph(attributePaths = {"parcelas", "historico", "comandosProcessados"})
  Optional<ContratoEmprestimoJpa> findByPropostaIdentificador(Long proposta);

  @Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
  @Query("select c from ContratoEmprestimoJpa c where c.identificador = :id")
  Optional<ContratoEmprestimoJpa> bloquear(Long id);

  @Query(
      "select new"
          + " br.com.cesbank.cesbank.aplicacao.credito.contratoemprestimo.ContratoEmprestimoProjecao(c.identificador,c.situacao,c.conta,c.valor,c.saldoPrincipal)"
          + " from ContratoEmprestimoJpa c where c.cliente = :cliente")
  org.springframework.data.domain.Page<
          br.com.cesbank.cesbank.aplicacao.credito.contratoemprestimo.ContratoEmprestimoProjecao>
      pesquisar(String cliente, org.springframework.data.domain.Pageable pageable);
}
