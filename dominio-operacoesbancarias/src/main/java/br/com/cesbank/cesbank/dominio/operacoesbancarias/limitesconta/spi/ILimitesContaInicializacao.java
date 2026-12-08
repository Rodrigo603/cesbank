package br.com.cesbank.cesbank.dominio.operacoesbancarias.limitesconta.spi;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.ContaBancariaIdentificador;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.limitesconta.ClienteLimites;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.limitesconta.LimitesConta;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.limitesconta.ValoresLimites;

/** Contrato interno para criar os limites iniciais junto com uma conta. */
public interface ILimitesContaInicializacao {
  LimitesConta inicializar(ContaBancariaIdentificador conta, ClienteLimites cliente,
      ValoresLimites valores);
}
