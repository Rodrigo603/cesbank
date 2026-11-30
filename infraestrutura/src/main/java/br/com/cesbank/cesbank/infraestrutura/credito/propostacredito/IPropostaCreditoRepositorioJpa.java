package br.com.cesbank.cesbank.infraestrutura.credito.propostacredito;

import java.util.*;
import org.springframework.data.jpa.repository.*;

public interface IPropostaCreditoRepositorioJpa extends JpaRepository<PropostaCreditoJpa, Long> {
  @Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
  Optional<PropostaCreditoJpa> findFirstByClienteOrderByIdentificadorAsc(String cliente);
}
