package br.com.cesbank.cesbank.dominio.operacoesbancarias.limitesconta.spi;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.ContaBancariaIdentificador;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.limitesconta.*;
import dev.sauloaraujo.d5.framework.dominio.spi.IAgregadoRepositorio;
import java.util.List;

public interface ILimitesContaRepositorio
    extends IAgregadoRepositorio<LimitesContaIdentificador, LimitesConta> {
  LimitesConta buscarPorConta(ContaBancariaIdentificador conta);
  default boolean pertenceAo(ContaBancariaIdentificador conta,ClienteLimites cliente) {return buscarPorConta(conta).getCliente().equals(cliente);}
  List<AlteracaoLimites> listarAlteracoes(ContaBancariaIdentificador conta);
}
