package br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.transferencia;

import br.com.cesbank.cesbank.infraestrutura.chavespix.vinculochavepix.VinculoChavePixJpa;
import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface IVinculoChavePixLeituraJpa extends Repository<VinculoChavePixJpa, Long> {
  @Query(
      "select v.conta from VinculoChavePixJpa v where v.identidadeVigente=:identidade"
          + " and v.situacao='ATIVA' order by v.identificador")
  List<String> contasComChaveAtiva(String identidade);
}
