package br.com.cesbank.cesbank.dominio.operacoesbancarias.limitesconta.spi;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.limitesconta.*;

public interface ITetosLimitesConsulta {
  TetosLimites consultar(ClienteLimites cliente);
  long consultarCarenciaHoras(ClienteLimites cliente);
}
