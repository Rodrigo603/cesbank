package br.com.cesbank.cesbank.infraestrutura.agendamentos.ocorrenciaexecucao;

import br.com.cesbank.cesbank.dominio.agendamentos.ocorrenciaexecucao.*;
import br.com.cesbank.cesbank.dominio.agendamentos.ocorrenciaexecucao.spi.*;
import dev.sauloaraujo.d5.framework.dominio.AgregadoInexistenteExcecao;
import dev.sauloaraujo.d5.framework.infraestrutura.AgregadoRepositorioAbstrato;
import java.util.*;

public final class OcorrenciaExecucaoRepositorio
    extends AgregadoRepositorioAbstrato<
        OcorrenciaExecucaoIdentificador, OcorrenciaExecucao, Long, OcorrenciaExecucaoJpa>
    implements IOcorrenciaExecucaoRepositorio {
  private final IOcorrenciaExecucaoRepositorioJpa jpa;
  private final jakarta.persistence.EntityManager em;
  private final br.com.cesbank.cesbank.infraestrutura.agendamentos.agendamento
          .IAgendamentoRepositorioJpa
      series;

  public OcorrenciaExecucaoRepositorio(
      IOcorrenciaExecucaoRepositorioJpa jpa,
      br.com.cesbank.cesbank.infraestrutura.agendamentos.agendamento.IAgendamentoRepositorioJpa
          series,
      jakarta.persistence.EntityManager em) {
    super(jpa, OcorrenciaExecucaoServico.IDENTIFICADOR_INEXISTENTE_MODELO);
    this.jpa = Objects.requireNonNull(jpa);
    this.em = Objects.requireNonNull(em);
    this.series = Objects.requireNonNull(series);
  }

  @Override
  protected OcorrenciaExecucaoJpa paraJpa(OcorrenciaExecucao a) {
    Objects.requireNonNull(a);
    var entidade =
        OcorrenciaExecucaoJpa.de(
            a, series.getReferenceById(Long.valueOf(a.getAgendamento().toString())));
    a.getIdentificador()
        .ifPresent(
            id ->
                entidade.definirVersao(
                    jpa.findById(paraIdentificadorJpa(id)).orElseThrow().getVersao()));
    return entidade;
  }

  @Override
  protected OcorrenciaExecucao paraAgregado(OcorrenciaExecucaoJpa e) {
    return Objects.requireNonNull(e).paraDominio();
  }

  @Override
  protected Long paraIdentificadorJpa(OcorrenciaExecucaoIdentificador id) {
    try {
      return Long.valueOf(Objects.requireNonNull(id).toString());
    } catch (NumberFormatException erro) {
      throw new AgregadoInexistenteExcecao("Identificador inexistente");
    }
  }

  @Override
  public boolean existePorIdentificador(OcorrenciaExecucaoIdentificador id) {
    try {
      return super.existePorIdentificador(id);
    } catch (AgregadoInexistenteExcecao erro) {
      return false;
    }
  }

  @Override
  public void bloquear(OcorrenciaExecucaoIdentificador id) {
    var entidade = jpa.findById(paraIdentificadorJpa(id)).orElseThrow();
    // Refresh não deve descartar uma confirmação ainda pendente de flush nesta transação.
    em.flush();
    // Recarregar após adquirir o bloqueio evita reutilizar estado anterior à transação concorrente.
    em.refresh(entidade, jakarta.persistence.LockModeType.PESSIMISTIC_WRITE);
  }

  @Override
  public OcorrenciaExecucao buscarPorReferencia(String referencia) {
    var id =
        jpa.identificarPorReferencia(Objects.requireNonNull(referencia))
            .orElseThrow(() -> new NoSuchElementException("Ocorrência inexistente"));
    return buscarPorIdentificador(new OcorrenciaExecucaoIdentificador(id.toString()));
  }

  @Override
  public java.util.List<OcorrenciaExecucaoIdentificador> daSerie(
      br.com.cesbank.cesbank.dominio.agendamentos.agendamento.AgendamentoIdentificador serie) {
    return jpa.daSerie(Long.valueOf(serie.toString())).stream()
        .map(i -> new OcorrenciaExecucaoIdentificador(i.toString()))
        .toList();
  }

  @Override
  public java.util.List<OcorrenciaExecucaoIdentificador> trabalhos(
      java.time.Instant instante, int limite) {
    org.apache.commons.lang3.Validate.isTrue(limite > 0 && limite <= 100, "Lote entre 1 e 100");
    return jpa
        .trabalhos(instante, org.springframework.data.domain.PageRequest.of(0, limite))
        .stream()
        .map(i -> new OcorrenciaExecucaoIdentificador(i.toString()))
        .toList();
  }

  @Override
  public java.util.List<OcorrenciaExecucaoIdentificador> avisosPendentes(
      java.time.Instant instante, int limite) {
    org.apache.commons.lang3.Validate.isTrue(limite > 0 && limite <= 100, "Lote entre 1 e 100");
    return jpa
        .avisosPendentes(
            Objects.requireNonNull(instante),
            org.springframework.data.domain.PageRequest.of(0, limite))
        .stream()
        .map(i -> new OcorrenciaExecucaoIdentificador(i.toString()))
        .toList();
  }
}
