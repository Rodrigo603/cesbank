package br.com.cesbank.cesbank.infraestrutura.agendamentos.agendamento;

import java.util.*;
import org.springframework.data.jpa.repository.*;

public interface IAgendamentoRepositorioJpa extends JpaRepository<AgendamentoJpa, Long> {
  @Query(
      "select new"
          + " br.com.cesbank.cesbank.aplicacao.agendamentos.agendamento.AgendamentoProjecao(a.identificador,a.conta,a.frequencia,a.inicio,a.encerrado)"
          + " from AgendamentoJpa a where a.cliente=:cliente")
  org.springframework.data.domain.Page<
          br.com.cesbank.cesbank.aplicacao.agendamentos.agendamento.AgendamentoProjecao>
      pesquisar(String cliente, org.springframework.data.domain.Pageable pageable);

  boolean existsByRequisicao(String requisicao);

  Optional<AgendamentoJpa> findByRequisicao(String requisicao);
}
