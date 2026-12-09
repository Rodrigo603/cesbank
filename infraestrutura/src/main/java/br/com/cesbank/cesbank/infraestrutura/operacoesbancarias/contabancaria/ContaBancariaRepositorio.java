package br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.contabancaria;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.spi.IContaBancariaRepositorio;
import dev.sauloaraujo.d5.framework.dominio.AgregadoInexistenteExcecao;
import dev.sauloaraujo.d5.framework.infraestrutura.AgregadoRepositorioAbstrato;
import jakarta.persistence.*;
import java.util.*;

public final class ContaBancariaRepositorio
    extends AgregadoRepositorioAbstrato<
        ContaBancariaIdentificador, ContaBancaria, Long, ContaBancariaJpa>
    implements IContaBancariaRepositorio {
  private final IContaBancariaRepositorioJpa jpa;
  private final EntityManager em;
  private final Optional<
          br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.spi
              .IAutorizacaoDebitoConjunto>
      aprovador;

  public ContaBancariaRepositorio(IContaBancariaRepositorioJpa jpa, EntityManager em) {
    this(jpa, em, Optional.empty());
  }

  @org.springframework.beans.factory.annotation.Autowired
  public ContaBancariaRepositorio(
      IContaBancariaRepositorioJpa jpa,
      EntityManager em,
      Optional<
              br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.spi
                  .IAutorizacaoDebitoConjunto>
          aprovador) {
    super(jpa, ContaBancariaServico.IDENTIFICADOR_INEXISTENTE_MODELO);
    this.jpa = Objects.requireNonNull(jpa);
    this.em = Objects.requireNonNull(em);
    this.aprovador = Objects.requireNonNull(aprovador);
  }

  @Override
  protected ContaBancariaJpa paraJpa(ContaBancaria conta) {
    var j = ContaBancariaJpa.de(Objects.requireNonNull(conta));
    conta
        .getIdentificador()
        .ifPresent(id ->
            j.definirVersao(jpa.findById(paraIdentificadorJpa(id)).orElseThrow().getVersao()));
    return j;
  }

  @Override
  protected ContaBancaria paraAgregado(ContaBancariaJpa j) {
    var conta = Objects.requireNonNull(j).paraDominio();
    aprovador.ifPresent(conta::vincularAutorizador);
    return conta;
  }

  @Override
  protected Long paraIdentificadorJpa(ContaBancariaIdentificador id) {
    try {
      return Long.valueOf(Objects.requireNonNull(id).toString());
    } catch (NumberFormatException erro) {
      throw new AgregadoInexistenteExcecao(
          ContaBancariaServico.IDENTIFICADOR_INEXISTENTE_MODELO.formatted(id));
    }
  }

  @Override
  public boolean existePorIdentificador(ContaBancariaIdentificador id) {
    try {
      return super.existePorIdentificador(id);
    } catch (AgregadoInexistenteExcecao erro) {
      return false;
    }
  }

  @Override
  public ContaBancaria buscarPorDadosBancarios(DadosBancarios dados) {
    Objects.requireNonNull(dados);
    return jpa.findByInstituicaoAndAgenciaAndNumero(
            dados.instituicao(), dados.agencia(), dados.numero())
        .map(this::paraAgregado)
        .orElseThrow(() -> new NoSuchElementException("Conta bancária inexistente"));
  }

  @Override
  public boolean existePorDadosBancarios(DadosBancarios dados) {
    Objects.requireNonNull(dados);
    return jpa.existsByInstituicaoAndAgenciaAndNumero(
        dados.instituicao(), dados.agencia(), dados.numero());
  }

  @Override
  public boolean existePorReferenciaAbertura(String referencia) {
    return jpa.existsByReferenciaAbertura(Objects.requireNonNull(referencia));
  }

  @Override
  public ContaBancaria buscarPorReferenciaAbertura(String referencia) {
    return jpa.findByReferenciaAbertura(Objects.requireNonNull(referencia))
        .map(this::paraAgregado)
        .orElseThrow(() -> new NoSuchElementException("Conta bancária inexistente"));
  }

  @Override
  public void bloquear(ContaBancariaIdentificador id) {
    // Preserva movimentações anteriores da mesma transação antes de reler o saldo sob bloqueio.
    em.flush();
    var entidade =
        jpa.findById(paraIdentificadorJpa(id))
            .orElseThrow(() ->
                new AgregadoInexistenteExcecao(
                    ContaBancariaServico.IDENTIFICADOR_INEXISTENTE_MODELO.formatted(id)));
    em.refresh(entidade, LockModeType.PESSIMISTIC_WRITE);
  }
}
