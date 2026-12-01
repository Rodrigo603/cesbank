package br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.spi;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.*;
import dev.sauloaraujo.d5.framework.dominio.spi.IAgregadoRepositorio;

public interface IContaBancariaRepositorio
    extends IAgregadoRepositorio<ContaBancariaIdentificador, ContaBancaria> {
  ContaBancaria buscarPorDadosBancarios(DadosBancarios dadosBancarios);

  void bloquear(ContaBancariaIdentificador identificador);
}
