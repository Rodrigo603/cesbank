package br.com.cesbank.cesbank.infraestrutura.agendamentos.agendamento;

import br.com.cesbank.cesbank.dominio.agendamentos.agendamento.*;
import br.com.cesbank.cesbank.dominio.agendamentos.agendamento.spi.*;
import dev.sauloaraujo.d5.framework.dominio.AgregadoInexistenteExcecao;
import dev.sauloaraujo.d5.framework.infraestrutura.AgregadoRepositorioAbstrato;
import java.util.*;

public final class AgendamentoRepositorio
    extends AgregadoRepositorioAbstrato<AgendamentoIdentificador, Agendamento, Long, AgendamentoJpa>
    implements IAgendamentoRepositorio {
  private final IAgendamentoRepositorioJpa jpa;
  private final jakarta.persistence.EntityManager em;

  public AgendamentoRepositorio(
      IAgendamentoRepositorioJpa jpa, jakarta.persistence.EntityManager em) {
    super(jpa, AgendamentoServico.IDENTIFICADOR_INEXISTENTE_MODELO);
    this.jpa = Objects.requireNonNull(jpa);
    this.em = Objects.requireNonNull(em);
  }

  @Override
  protected AgendamentoJpa paraJpa(Agendamento a) {
    Objects.requireNonNull(a);
    var entidade = AgendamentoJpa.de(a);
    a.getIdentificador()
        .ifPresent(
            id ->
                entidade.definirVersao(
                    jpa.findById(paraIdentificadorJpa(id)).orElseThrow().getVersao()));
    return entidade;
  }

  @Override
  protected Agendamento paraAgregado(AgendamentoJpa e) {
    return Objects.requireNonNull(e).paraDominio();
  }

  @Override
  protected Long paraIdentificadorJpa(AgendamentoIdentificador id) {
    try {
      return Long.valueOf(Objects.requireNonNull(id).toString());
    } catch (NumberFormatException erro) {
      throw new AgregadoInexistenteExcecao("Identificador inexistente");
    }
  }

  @Override
  public boolean existePorIdentificador(AgendamentoIdentificador id) {
    try {
      return super.existePorIdentificador(id);
    } catch (AgregadoInexistenteExcecao erro) {
      return false;
    }
  }

  @Override
  public void bloquear(AgendamentoIdentificador id) {
    var entidade = jpa.findById(paraIdentificadorJpa(id)).orElseThrow();
    // Recarregar após adquirir o bloqueio evita reutilizar estado anterior à transação concorrente.
    em.refresh(entidade, jakarta.persistence.LockModeType.PESSIMISTIC_WRITE);
  }

  @Override
  public boolean existePorRequisicao(String r) {
    return jpa.existsByRequisicao(r);
  }

  @Override
  public Agendamento buscarPorRequisicao(String r) {
    return jpa.findByRequisicao(r).orElseThrow().paraDominio();
  }
}
