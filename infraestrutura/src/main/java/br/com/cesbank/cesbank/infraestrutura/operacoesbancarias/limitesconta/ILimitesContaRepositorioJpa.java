package br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.limitesconta;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ILimitesContaRepositorioJpa extends JpaRepository<LimitesContaJpa, Long> {
  Optional<LimitesContaJpa> findByContaIdentificador(Long identificador);
}
