package br.com.cesbank.cesbank.infraestrutura.credito.propostacredito;

import br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.lancamentoconta.LancamentoContaJpa;
import java.math.BigDecimal;
import java.time.Instant;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

/** Consulta exclusiva F9, somente leitura sobre os registros bancários já existentes. */
public interface IHistoricoMovimentacaoCreditoJpa extends Repository<LancamentoContaJpa, Long> {
  @Query(
      "select coalesce(sum(l.valor),0) from LancamentoContaJpa l where (l.conta.cliente=:cliente or exists (select t.cliente from l.conta.titulares t where t.cliente=:cliente)) and"
          + " l.moeda='BRL' and l.instante>=:inicio and l.instante<:fim and"
          + " l.natureza=br.com.cesbank.cesbank.dominio.operacoesbancarias.lancamentoconta.NaturezaLancamento.CREDITO"
          + " and l.tipo<>br.com.cesbank.cesbank.dominio.operacoesbancarias.lancamentoconta.TipoLancamento.EMPRESTIMO"
          + " and not exists (select t.identificador from TransferenciaJpa t where"
          + " t.identificador=l.referencia and t.contaOrigem.cliente=:cliente and"
          + " t.contaDestino.cliente=:cliente)")
  BigDecimal totalCreditos(String cliente, Instant inicio, Instant fim);
}
