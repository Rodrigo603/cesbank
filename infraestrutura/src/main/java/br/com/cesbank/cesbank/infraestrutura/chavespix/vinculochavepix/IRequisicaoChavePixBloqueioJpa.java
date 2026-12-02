package br.com.cesbank.cesbank.infraestrutura.chavespix.vinculochavepix;

import jakarta.persistence.LockModeType;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface IRequisicaoChavePixBloqueioJpa
    extends JpaRepository<RequisicaoChavePixBloqueioJpa, String> {
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select r from RequisicaoChavePixBloqueioJpa r where r.requestId=:requestId")
  Optional<RequisicaoChavePixBloqueioJpa> buscarBloqueada(
      @Param("requestId") String requestId);
}