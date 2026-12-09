package br.com.cesbank.cesbank.infraestrutura.investimentos.caixinha;

import br.com.cesbank.cesbank.dominio.investimentos.caixinha.*;
import br.com.cesbank.cesbank.dominio.investimentos.caixinha.spi.ICaixinhaRepositorio;
import br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.contabancaria.IContaBancariaRepositorioJpa;
import dev.sauloaraujo.d5.framework.dominio.AgregadoInexistenteExcecao;
import dev.sauloaraujo.d5.framework.infraestrutura.AgregadoRepositorioAbstrato;
import jakarta.persistence.*;
import java.util.*;

public final class CaixinhaRepositorio
    extends AgregadoRepositorioAbstrato<CaixinhaIdentificador, Caixinha, Long, CaixinhaJpa>
    implements ICaixinhaRepositorio {
  private final ICaixinhaRepositorioJpa jpa;
  private final IContaBancariaRepositorioJpa contas;
  private final EntityManager em;

  public CaixinhaRepositorio(
      ICaixinhaRepositorioJpa jpa, IContaBancariaRepositorioJpa contas, EntityManager em) {
    super(jpa, CaixinhaServico.IDENTIFICADOR_INEXISTENTE_MODELO);
    this.jpa = Objects.requireNonNull(jpa);
    this.contas = Objects.requireNonNull(contas);
    this.em = Objects.requireNonNull(em);
  }

  @Override
  protected CaixinhaJpa paraJpa(Caixinha c) {
    var j = CaixinhaJpa.de(Objects.requireNonNull(c),
        contas.getReferenceById(Long.valueOf(c.getConta().toString())));
    c.getIdentificador().ifPresent(id ->
        j.definirVersao(jpa.findById(paraIdentificadorJpa(id)).orElseThrow().getVersao()));
    return j;
  }

  @Override
  protected Caixinha paraAgregado(CaixinhaJpa j) {
    return Objects.requireNonNull(j).paraDominio();
  }

  @Override
  protected Long paraIdentificadorJpa(CaixinhaIdentificador id) {
    try {
      return Long.valueOf(Objects.requireNonNull(id).toString());
    } catch (NumberFormatException erro) {
      throw new AgregadoInexistenteExcecao(CaixinhaServico.IDENTIFICADOR_INEXISTENTE_MODELO.formatted(id));
    }
  }

  @Override
  public boolean existePorIdentificador(CaixinhaIdentificador id) {
    try {
      return super.existePorIdentificador(id);
    } catch (AgregadoInexistenteExcecao erro) {
      return false;
    }
  }

  @Override
  public void bloquear(CaixinhaIdentificador id) {
    var entidade = jpa.findById(paraIdentificadorJpa(id)).orElseThrow(() ->
        new AgregadoInexistenteExcecao(CaixinhaServico.IDENTIFICADOR_INEXISTENTE_MODELO.formatted(id)));
    em.refresh(entidade, LockModeType.PESSIMISTIC_WRITE);
  }

  @Override
  public List<CaixinhaIdentificador> identificarAtivas() {
    return jpa.ativas().stream().map(id -> new CaixinhaIdentificador(id.toString())).toList();
  }

  @Override
  public List<CaixinhaIdentificador> identificarPorCliente(String cliente) {
    return jpa.porCliente(Objects.requireNonNull(cliente)).stream()
        .map(id -> new CaixinhaIdentificador(id.toString())).toList();
  }

  @Override
  public long contarAtivasPorCliente(String cliente) {
    return jpa.contarAtivas(Objects.requireNonNull(cliente));
  }
}
