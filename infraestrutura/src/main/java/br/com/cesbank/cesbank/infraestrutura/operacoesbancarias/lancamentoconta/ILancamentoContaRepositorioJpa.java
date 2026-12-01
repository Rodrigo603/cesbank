package br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.lancamentoconta;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.lancamentoconta.NaturezaLancamento;
import java.util.List;
import org.springframework.data.jpa.repository.*;

public interface ILancamentoContaRepositorioJpa extends JpaRepository<LancamentoContaJpa, Long> {
  @Query(
      "select l.identificador from LancamentoContaJpa l where l.conta.identificador=:conta"
          + " and l.natureza=:natureza and l.referencia=:referencia order by l.identificador")
  List<Long> identificarPorReferencia(Long conta, NaturezaLancamento natureza, String referencia);
}
