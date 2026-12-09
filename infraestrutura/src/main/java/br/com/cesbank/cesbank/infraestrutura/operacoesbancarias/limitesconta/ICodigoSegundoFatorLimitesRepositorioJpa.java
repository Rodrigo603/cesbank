package br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.limitesconta;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ICodigoSegundoFatorLimitesRepositorioJpa
    extends JpaRepository<CodigoSegundoFatorLimitesJpa, Long> {
  List<CodigoSegundoFatorLimitesJpa> findByClienteAndEncerradoFalse(String cliente);

  Optional<CodigoSegundoFatorLimitesJpa> findFirstByClienteAndEncerradoFalseOrderByIdentificadorDesc(
      String cliente);
}
