package br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.transferencia;

import br.com.cesbank.cesbank.aplicacao.operacoesbancarias.transferencia.TransferenciaProjecao;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.SituacaoTransacao;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;

public interface ITransferenciaRepositorioJpa extends JpaRepository<TransferenciaJpa, String> {
  boolean existsByIdRequisicao(String idRequisicao);

  Optional<TransferenciaJpa> findByIdRequisicao(String idRequisicao);

  @Query(
      "select coalesce(sum(t.valor), 0) from TransferenciaJpa t"
          + " where t.contaOrigem.identificador=:conta and t.criadaEm>=:inicio"
          + " and t.criadaEm<:fim and t.situacao in :situacoes")
  BigDecimal somarTransferido(
      Long conta, Instant inicio, Instant fim, Collection<SituacaoTransacao> situacoes);

  @Query(
      "select new"
          + " br.com.cesbank.cesbank.aplicacao.operacoesbancarias.transferencia.TransferenciaProjecao("
          + "t.identificador,t.criadaEm,t.valor,t.moeda,t.situacao,t.recusa,t.forma,t.chave,"
          + "t.destinoAgencia,t.destinoNumero,t.cmpRecebedorNome)"
          + " from TransferenciaJpa t where t.cliente=:cliente or exists (select c.cliente from t.contaOrigem.titulares c where c.cliente=:cliente)")
  Page<TransferenciaProjecao> pesquisar(String cliente, Pageable pageable);
}
