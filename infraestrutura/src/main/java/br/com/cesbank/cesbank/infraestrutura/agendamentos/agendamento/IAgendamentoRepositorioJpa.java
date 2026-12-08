package br.com.cesbank.cesbank.infraestrutura.agendamentos.agendamento;

import br.com.cesbank.cesbank.aplicacao.agendamentos.agendamento.AgendamentoProjecao;
import java.util.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;

public interface IAgendamentoRepositorioJpa extends JpaRepository<AgendamentoJpa, Long> {
  @Query(
      "select new"
          + " br.com.cesbank.cesbank.aplicacao.agendamentos.agendamento.AgendamentoProjecao("
          + "a.identificador,a.conta,a.frequencia,a.inicio,a.encerrado)"
          + " from AgendamentoJpa a where a.cliente=:cliente")
  Page<AgendamentoProjecao> pesquisar(String cliente, Pageable pageable);

  boolean existsByRequisicao(String requisicao);

  Optional<AgendamentoJpa> findByRequisicao(String requisicao);
}
