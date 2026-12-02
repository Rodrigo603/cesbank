package br.com.cesbank.cesbank.infraestrutura.chavespix.vinculochavepix;

import jakarta.persistence.LockModeType;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface IRequisicaoChavePixRepositorioJpa
    extends JpaRepository<RequisicaoChavePixJpa, String> {
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select r from RequisicaoChavePixJpa r where r.requestId=:id")
  Optional<RequisicaoChavePixJpa> buscarBloqueada(@Param("id") String id);
}