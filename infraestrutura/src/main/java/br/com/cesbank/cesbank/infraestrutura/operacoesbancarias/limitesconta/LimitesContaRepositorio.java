package br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.limitesconta;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.ContaBancariaIdentificador;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.limitesconta.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.limitesconta.spi.ILimitesContaRepositorio;
import br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.contabancaria.ContaBancariaJpa;
import dev.sauloaraujo.d5.framework.dominio.AgregadoInexistenteExcecao;
import dev.sauloaraujo.d5.framework.infraestrutura.AgregadoRepositorioAbstrato;
import jakarta.persistence.EntityManager;
import java.util.*;

public final class LimitesContaRepositorio extends AgregadoRepositorioAbstrato<
    LimitesContaIdentificador, LimitesConta, Long, LimitesContaJpa>
    implements ILimitesContaRepositorio {
  private final ILimitesContaRepositorioJpa jpa;
  private final EntityManager em;
  private final EntityManager contaEntityManager;

  public LimitesContaRepositorio(ILimitesContaRepositorioJpa jpa, EntityManager em) {
    super(jpa, LimitesContaServico.IDENTIFICADOR_INEXISTENTE_MODELO);
    this.jpa = Objects.requireNonNull(jpa); this.em = Objects.requireNonNull(em);
    this.contaEntityManager = em;
  }
  @Override public boolean pertenceAo(ContaBancariaIdentificador conta,ClienteLimites cliente) {
    return contaEntityManager.createQuery(
        "select count(c) from ContaBancariaJpa c where c.identificador=:conta and "
        + "(c.cliente=:cliente or exists (select t.cliente from c.titulares t where t.cliente=:cliente))", Long.class)
        .setParameter("conta",Long.valueOf(conta.toString()))
        .setParameter("cliente",cliente.identificador()).getSingleResult()>0;
  }
  @Override protected LimitesContaJpa paraJpa(LimitesConta a) {
    var id = a.getConta().toString();
    var conta = contaEntityManager.getReference(ContaBancariaJpa.class, Long.valueOf(id));
    var j = LimitesContaJpa.de(a, conta);
    a.getIdentificador().ifPresent(i -> j.definirVersao(jpa.findById(Long.valueOf(i.toString())).orElseThrow().getVersao()));
    return j;
  }
  @Override protected LimitesConta paraAgregado(LimitesContaJpa j) { return j.paraDominio(); }
  @Override protected Long paraIdentificadorJpa(LimitesContaIdentificador id) {
    try { return Long.valueOf(Objects.requireNonNull(id).toString()); }
    catch (NumberFormatException e) { throw new AgregadoInexistenteExcecao("Limites da conta inexistentes: " + id); }
  }
  @Override public boolean existePorIdentificador(LimitesContaIdentificador id) {
    try { return super.existePorIdentificador(id); } catch (AgregadoInexistenteExcecao e) { return false; }
  }
  @Override public LimitesConta buscarPorConta(ContaBancariaIdentificador conta) {
    var id = Long.valueOf(Objects.requireNonNull(conta).toString());
    return jpa.findByContaIdentificador(id).map(LimitesContaJpa::paraDominio)
        .orElseThrow(() -> new NoSuchElementException("Limites da conta inexistentes: " + conta));
  }
  @Override public List<AlteracaoLimites> listarAlteracoes(ContaBancariaIdentificador conta) {
    return buscarPorConta(conta).getAlteracoes();
  }
}
