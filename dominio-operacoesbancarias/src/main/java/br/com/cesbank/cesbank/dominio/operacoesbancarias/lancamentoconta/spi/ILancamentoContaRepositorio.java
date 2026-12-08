package br.com.cesbank.cesbank.dominio.operacoesbancarias.lancamentoconta.spi;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.ContaBancariaIdentificador;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.Dinheiro;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.lancamentoconta.*;
import dev.sauloaraujo.d5.framework.dominio.spi.IAgregadoRepositorio;
import java.time.Instant;

public interface ILancamentoContaRepositorio
    extends IAgregadoRepositorio<LancamentoContaIdentificador, LancamentoConta> {
  boolean existePorReferencia(
      ContaBancariaIdentificador conta, NaturezaLancamento natureza, String referencia);

  LancamentoContaIdentificador identificarPorReferencia(
      ContaBancariaIdentificador conta, NaturezaLancamento natureza, String referencia);

  Dinheiro somarDebitosPorReferencia(
      ContaBancariaIdentificador conta, String prefixoReferencia, Instant inicio, Instant fim);
}
