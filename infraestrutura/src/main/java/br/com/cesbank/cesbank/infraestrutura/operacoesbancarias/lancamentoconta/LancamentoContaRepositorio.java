package br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.lancamentoconta;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.lancamentoconta.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.lancamentoconta.spi.ILancamentoContaRepositorio;
import br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.contabancaria.IContaBancariaRepositorioJpa;
import dev.sauloaraujo.d5.framework.dominio.AgregadoInexistenteExcecao;
import dev.sauloaraujo.d5.framework.infraestrutura.AgregadoRepositorioAbstrato;
import java.util.Objects;

public final class LancamentoContaRepositorio
    extends AgregadoRepositorioAbstrato<
        LancamentoContaIdentificador, LancamentoConta, Long, LancamentoContaJpa>
    implements ILancamentoContaRepositorio {
  private final IContaBancariaRepositorioJpa contas;

  public LancamentoContaRepositorio(
      ILancamentoContaRepositorioJpa jpa, IContaBancariaRepositorioJpa contas) {
    super(jpa, LancamentoContaServico.IDENTIFICADOR_INEXISTENTE_MODELO);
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
  public boolean existePorIdentificador(LancamentoContaIdentificador id) {
    try {
      return super.existePorIdentificador(id);
    } catch (AgregadoInexistenteExcecao erro) {
      return false;
    }
  }
}
