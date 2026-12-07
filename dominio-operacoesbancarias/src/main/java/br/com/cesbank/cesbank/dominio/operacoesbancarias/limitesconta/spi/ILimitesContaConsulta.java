package br.com.cesbank.cesbank.dominio.operacoesbancarias.limitesconta.spi;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.ContaBancariaIdentificador;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.limitesconta.ClienteLimites;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.limitesconta.LimitesConta;

/** Contrato de leitura dos limites efetivos para outros fluxos bancários. */
public interface ILimitesContaConsulta {
  LimitesConta consultar(ContaBancariaIdentificador conta, ClienteLimites cliente);
}
