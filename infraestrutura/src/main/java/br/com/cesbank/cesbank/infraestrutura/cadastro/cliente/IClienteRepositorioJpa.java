package br.com.cesbank.cesbank.infraestrutura.cadastro.cliente;

import java.util.*;
import org.springframework.data.jpa.repository.*;

public interface IClienteRepositorioJpa extends JpaRepository<ClienteJpa, Long> {
  @Override
  @EntityGraph(attributePaths = {"contatos"})
  Optional<ClienteJpa> findById(Long id);

  boolean existsByCpfAndIdentificadorNot(String cpf, Long ignorado);

  boolean existsByCpf(String cpf);

  @EntityGraph(attributePaths = {"contatos"})
  Optional<ClienteJpa> findByCpf(String cpf);
}
