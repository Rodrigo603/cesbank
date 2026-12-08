package br.com.cesbank.cesbank.infraestrutura.agendamentos.ocorrenciaexecucao;

import java.time.Instant;
import java.util.*;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;

public interface IOcorrenciaExecucaoRepositorioJpa
    extends JpaRepository<OcorrenciaExecucaoJpa, Long> {
  @Override
  @EntityGraph(attributePaths = {"agendamento", "tentativas"})
  Optional<OcorrenciaExecucaoJpa> findById(Long id);

  @EntityGraph(attributePaths = {"agendamento", "tentativas"})
  List<OcorrenciaExecucaoJpa> findByAgendamentoIdentificadorOrderByNumero(Long serie);

  @Query(
      "select o.identificador from OcorrenciaExecucaoJpa o where o.agendamento.identificador=:serie"
          + " order by o.numero")
  List<Long> daSerie(Long serie);

  @Query("select o.identificador from OcorrenciaExecucaoJpa o where o.referencia=:referencia")
  Optional<Long> identificarPorReferencia(String referencia);

  @Query(
      """
      select o.identificador from OcorrenciaExecucaoJpa o
      where o.proxima<=:instante
        and (o.situacao='PENDENTE' or (o.situacao='FALHADA' and o.aviso=false))
      order by case when o.situacao='PENDENTE' then 0 else 1 end,o.proxima,o.identificador
      """)
  List<Long> trabalhos(Instant instante, Pageable pageable);

  @Query(
      "select o.identificador from OcorrenciaExecucaoJpa o"
          + " where o.proxima<=:instante and o.situacao='FALHADA' and o.aviso=false"
          + " order by o.proxima,o.identificador")
  List<Long> avisosPendentes(Instant instante, Pageable pageable);
}
