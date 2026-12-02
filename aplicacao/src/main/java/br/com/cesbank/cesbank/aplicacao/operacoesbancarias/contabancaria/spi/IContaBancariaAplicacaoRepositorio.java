package br.com.cesbank.cesbank.aplicacao.operacoesbancarias.contabancaria.spi;

import br.com.cesbank.cesbank.aplicacao.operacoesbancarias.contabancaria.*;
import dev.sauloaraujo.d5.framework.aplicacao.IOrdenacao;
import dev.sauloaraujo.d5.framework.aplicacao.spi.IAgregadoAplicacaoRepositorio;

public interface IContaBancariaAplicacaoRepositorio
    extends IAgregadoAplicacaoRepositorio<ContaBancariaProjecao, ContaBancariaConsulta> {
  enum Ordenacao implements IOrdenacao<ContaBancariaProjecao> {
    IDENTIFICADOR
  }
}
