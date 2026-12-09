package br.com.cesbank.cesbank.infraestrutura.credito.contratoemprestimo;

import br.com.cesbank.cesbank.dominio.credito.contratoemprestimo.*;
import br.com.cesbank.cesbank.dominio.credito.contratoemprestimo.spi.*;
import dev.sauloaraujo.d5.framework.dominio.AgregadoInexistenteExcecao;
import dev.sauloaraujo.d5.framework.infraestrutura.AgregadoRepositorioAbstrato;
import java.util.*;

public final class ContratoEmprestimoRepositorio
    extends AgregadoRepositorioAbstrato<
        ContratoEmprestimoIdentificador, ContratoEmprestimo, Long, ContratoEmprestimoJpa>
    implements IContratoEmprestimoRepositorio {
  private final IContratoEmprestimoRepositorioJpa jpa;
  private final Optional<jakarta.persistence.EntityManager> em;
  private final br.com.cesbank.cesbank.infraestrutura.credito.propostacredito
          .IPropostaCreditoRepositorioJpa
      propostas;

  public ContratoEmprestimoRepositorio(
      IContratoEmprestimoRepositorioJpa jpa,
      br.com.cesbank.cesbank.infraestrutura.credito.propostacredito.IPropostaCreditoRepositorioJpa
          propostas) {
    this(jpa, propostas, Optional.empty());
  }

  @org.springframework.beans.factory.annotation.Autowired
  public ContratoEmprestimoRepositorio(
      IContratoEmprestimoRepositorioJpa jpa,
      br.com.cesbank.cesbank.infraestrutura.credito.propostacredito.IPropostaCreditoRepositorioJpa
          propostas,
      jakarta.persistence.EntityManager em) {
    this(jpa, propostas, Optional.of(Objects.requireNonNull(em)));
  }

  private ContratoEmprestimoRepositorio(
      IContratoEmprestimoRepositorioJpa jpa,
      br.com.cesbank.cesbank.infraestrutura.credito.propostacredito.IPropostaCreditoRepositorioJpa
          propostas,
      Optional<jakarta.persistence.EntityManager> em) {
    super(jpa, ContratoEmprestimoServico.IDENTIFICADOR_INEXISTENTE_MODELO);
    this.jpa = Objects.requireNonNull(jpa);
    this.propostas = Objects.requireNonNull(propostas);
    this.em = Objects.requireNonNull(em);
  }

  @Override
  protected ContratoEmprestimoJpa paraJpa(ContratoEmprestimo c) {
    Objects.requireNonNull(c);
    var e = ContratoEmprestimoJpa.de(c, propostas.getReferenceById(Long.valueOf(c.getProposta())));
    c.getIdentificador()
        .ifPresent(id ->
            e.definirVersao(jpa.findById(paraIdentificadorJpa(id)).orElseThrow().getVersao()));
    return e;
  }

  @Override
  protected ContratoEmprestimo paraAgregado(ContratoEmprestimoJpa e) {
    return Objects.requireNonNull(e).paraDominio();
  }

  @Override
  protected Long paraIdentificadorJpa(ContratoEmprestimoIdentificador id) {
    try {
      return Long.valueOf(Objects.requireNonNull(id).toString());
    } catch (NumberFormatException e) {
      throw new AgregadoInexistenteExcecao("Identificador inexistente");
    }
  }

  @Override
  public boolean existePorIdentificador(ContratoEmprestimoIdentificador id) {
    try {
      return super.existePorIdentificador(id);
    } catch (AgregadoInexistenteExcecao e) {
      return false;
    }
  }

  @Override
  public List<ContratoEmprestimo> ativosDoCliente(String cliente) {
    return jpa.findByClienteAndSituacaoIn(cliente, List.of("ATIVO", "EM_ATRASO")).stream()
        .map(ContratoEmprestimoJpa::paraDominio)
        .toList();
  }

  @Override
  public List<ContratoEmprestimo> comParcelasVencidas(java.time.LocalDate data) {
    return jpa
        .findBySituacaoInAndProximoVencimentoLessThanEqual(List.of("ATIVO", "EM_ATRASO"), data)
        .stream()
        .map(ContratoEmprestimoJpa::paraDominio)
        .toList();
  }

  @Override
  public boolean existePorProposta(String proposta) {
    return jpa.existsByPropostaIdentificador(Long.valueOf(proposta));
  }

  @Override
  public ContratoEmprestimo buscarPorProposta(String proposta) {
    return jpa.findByPropostaIdentificador(Long.valueOf(proposta)).orElseThrow().paraDominio();
  }

  @Override
  public void bloquear(ContratoEmprestimoIdentificador id) {
    if (em.isPresent()) {
      var e = em.orElseThrow();
      e.flush();
      var bloqueado = e.find(ContratoEmprestimoJpa.class, paraIdentificadorJpa(id));
      if (bloqueado == null) throw new NoSuchElementException("Contrato inexistente");
      // Atualiza também a versão que pode ter mudado enquanto aguardava o bloqueio.
      e.refresh(bloqueado, jakarta.persistence.LockModeType.PESSIMISTIC_WRITE);
    } else {
      jpa.bloquear(paraIdentificadorJpa(id)).orElseThrow();
    }
  }
}
