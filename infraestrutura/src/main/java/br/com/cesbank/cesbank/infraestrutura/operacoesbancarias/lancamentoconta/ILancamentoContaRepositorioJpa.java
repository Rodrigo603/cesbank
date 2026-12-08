package br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.lancamentoconta;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.lancamentoconta.NaturezaLancamento;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.*;

public interface ILancamentoContaRepositorioJpa extends JpaRepository<LancamentoContaJpa, Long> {
  @Query(
      "select coalesce(sum(l.valor), 0) from LancamentoContaJpa l where l.conta.identificador=:conta"
          + " and l.natureza=:natureza and l.referencia like :padrao and l.instante>=:inicio"
          + " and l.instante<:fim")
  BigDecimal somar(
      Long conta, NaturezaLancamento natureza, String padrao, Instant inicio, Instant fim);

  @Query(
      "select l.identificador from LancamentoContaJpa l where l.conta.identificador=:conta"
          + " and l.natureza=:natureza and l.referencia=:referencia order by l.identificador")
  List<Long> identificarPorReferencia(Long conta, NaturezaLancamento natureza, String referencia);
}
