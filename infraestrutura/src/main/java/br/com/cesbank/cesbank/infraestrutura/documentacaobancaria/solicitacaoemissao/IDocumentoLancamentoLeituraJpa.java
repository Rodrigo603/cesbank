package br.com.cesbank.cesbank.infraestrutura.documentacaobancaria.solicitacaoemissao;

import br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.lancamentoconta.LancamentoContaJpa;
import br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.transferencia.TransferenciaJpa;
import java.time.Instant;
import java.util.*;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

/** Consultas da F014 sobre registros existentes, sem expor comandos de escrita. */
public interface IDocumentoLancamentoLeituraJpa extends Repository<LancamentoContaJpa, Long> {
  @Query(
      "select l from LancamentoContaJpa l where l.conta.cliente=:cliente"
          + " and l.conta.identificador=:conta and l.instante>=:inicio and l.instante<:fim"
          + " order by l.instante,l.identificador")
  List<LancamentoContaJpa> extrato(String cliente, Long conta, Instant inicio, Instant fim);

  @Query(
      "select t from TransferenciaJpa t where t.identificador=:transacao"
          + " and (t.contaOrigem.identificador=:conta or t.contaDestino.identificador=:conta)")
  Optional<TransferenciaJpa> comprovante(Long conta, String transacao);

  @Query(
      "select distinct t from TransferenciaJpa t left join fetch t.historico"
          + " where t.identificador in :referencias"
          + " and (t.contaOrigem.identificador=:conta or t.contaDestino.identificador=:conta)")
  List<TransferenciaJpa> comprovantesDoExtrato(Long conta, Collection<String> referencias);
}
