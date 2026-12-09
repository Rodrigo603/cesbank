package br.com.cesbank.cesbank.infraestrutura.cadastro.solicitacaoaberturaconta;

import java.util.*;
import org.springframework.data.jpa.repository.*;

public interface ISolicitacaoAberturaContaRepositorioJpa
    extends JpaRepository<SolicitacaoAberturaContaJpa, Long> {
  @Override
  @EntityGraph(attributePaths = {"contatos", "documentos"})
  Optional<SolicitacaoAberturaContaJpa> findById(Long id);

  boolean existsByRequisicao(String requisicao);

  @EntityGraph(attributePaths = {"contatos", "documentos"})
  Optional<SolicitacaoAberturaContaJpa> findByRequisicao(String requisicao);
}
