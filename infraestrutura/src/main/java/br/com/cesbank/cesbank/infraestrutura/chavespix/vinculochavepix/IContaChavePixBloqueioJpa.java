package br.com.cesbank.cesbank.infraestrutura.chavespix.vinculochavepix;

import jakarta.persistence.LockModeType;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface IContaChavePixBloqueioJpa
    extends JpaRepository<ContaChavePixBloqueioJpa, String> {
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select c from ContaChavePixBloqueioJpa c where c.conta=:conta")
  Optional<ContaChavePixBloqueioJpa> buscarBloqueada(@Param("conta") String conta);
}