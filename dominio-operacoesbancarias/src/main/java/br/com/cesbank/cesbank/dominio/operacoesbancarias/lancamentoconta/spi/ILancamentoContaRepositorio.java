package br.com.cesbank.cesbank.dominio.operacoesbancarias.lancamentoconta.spi;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.lancamentoconta.*;
import dev.sauloaraujo.d5.framework.dominio.spi.IAgregadoRepositorio;

public interface ILancamentoContaRepositorio
    extends IAgregadoRepositorio<LancamentoContaIdentificador, LancamentoConta> {}
