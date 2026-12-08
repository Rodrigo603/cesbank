package br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.lancamentoconta;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.ContaBancariaIdentificador;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.Dinheiro;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.lancamentoconta.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.lancamentoconta.spi.ILancamentoContaRepositorio;
import br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.contabancaria.IContaBancariaRepositorioJpa;
import dev.sauloaraujo.d5.framework.dominio.AgregadoInexistenteExcecao;
import dev.sauloaraujo.d5.framework.infraestrutura.AgregadoRepositorioAbstrato;
import java.time.Instant;
import java.util.*;
import org.apache.commons.lang3.Validate;

public final class LancamentoContaRepositorio
    extends AgregadoRepositorioAbstrato<
        LancamentoContaIdentificador, LancamentoConta, Long, LancamentoContaJpa>
    implements ILancamentoContaRepositorio {
  private final ILancamentoContaRepositorioJpa jpa;
  private final IContaBancariaRepositorioJpa contas;

  public LancamentoContaRepositorio(
      ILancamentoContaRepositorioJpa jpa, IContaBancariaRepositorioJpa contas) {
    super(jpa, LancamentoContaServico.IDENTIFICADOR_INEXISTENTE_MODELO);
    this.jpa = Objects.requireNonNull(jpa);
    this.contas = Objects.requireNonNull(contas);
  }

  @Override
  protected LancamentoContaJpa paraJpa(LancamentoConta l) {
    Objects.requireNonNull(l);
    return LancamentoContaJpa.de(
        l, contas.getReferenceById(Long.valueOf(l.getConta().toString())));
  }

  @Override
  protected LancamentoConta paraAgregado(LancamentoContaJpa j) {
    return Objects.requireNonNull(j).paraDominio();
  }

  @Override
  protected Long paraIdentificadorJpa(LancamentoContaIdentificador id) {
    try {
      return Long.valueOf(Objects.requireNonNull(id).toString());
    } catch (NumberFormatException erro) {
      throw new AgregadoInexistenteExcecao(
          LancamentoContaServico.IDENTIFICADOR_INEXISTENTE_MODELO.formatted(id));
    }
  }

  @Override
  public boolean existePorReferencia(
      ContaBancariaIdentificador conta, NaturezaLancamento natureza, String referencia) {
    return !buscarReferencias(conta, natureza, referencia).isEmpty();
  }

  @Override
  public LancamentoContaIdentificador identificarPorReferencia(
      ContaBancariaIdentificador conta, NaturezaLancamento natureza, String referencia) {
    return buscarReferencias(conta, natureza, referencia).stream()
        .findFirst()
        .map(id -> new LancamentoContaIdentificador(id.toString()))
        .orElseThrow(() -> new NoSuchElementException("Lançamento inexistente"));
  }

  @Override
  public Dinheiro somarDebitosPorReferencia(
      ContaBancariaIdentificador conta, String prefixoReferencia, Instant inicio, Instant fim) {
    Objects.requireNonNull(conta);
    Validate.notBlank(prefixoReferencia, "Prefixo da referência obrigatório");
    Objects.requireNonNull(inicio);
    Objects.requireNonNull(fim);
    Long id;
    try {
      id = Long.valueOf(conta.toString());
    } catch (NumberFormatException erro) {
      return Dinheiro.zero(Dinheiro.REAL);
    }
    var padrao = semCuringas(prefixoReferencia) + "%";
    return new Dinheiro(
        jpa.somar(id, NaturezaLancamento.DEBITO, padrao, inicio, fim), Dinheiro.REAL);
  }

  private static String semCuringas(String prefixo) {
    return prefixo.replace("%", "").replace("_", "");
  }

  private List<Long> buscarReferencias(
      ContaBancariaIdentificador conta, NaturezaLancamento natureza, String referencia) {
    Objects.requireNonNull(conta);
    Objects.requireNonNull(natureza);
    Objects.requireNonNull(referencia);
    return jpa.identificarPorReferencia(Long.valueOf(conta.toString()), natureza, referencia);
  }

  @Override
  public boolean existePorIdentificador(LancamentoContaIdentificador id) {
    try {
      return super.existePorIdentificador(id);
    } catch (AgregadoInexistenteExcecao erro) {
      return false;
    }
  }
}
