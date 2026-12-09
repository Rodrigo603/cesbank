package br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.contabancaria;

import jakarta.persistence.LockModeType;
import java.util.*;
import org.springframework.data.jpa.repository.*;

public interface IAprovacaoDebitoConjuntoRepositorioJpa
    extends JpaRepository<AprovacaoDebitoConjuntoJpa, String> {
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select a from AprovacaoDebitoConjuntoJpa a where a.identificador=:id")
  Optional<AprovacaoDebitoConjuntoJpa> bloquear(String id);

  @Query("select a from AprovacaoDebitoConjuntoJpa a join a.titulares t where t=:cliente")
  List<AprovacaoDebitoConjuntoJpa> doTitular(String cliente);
}
