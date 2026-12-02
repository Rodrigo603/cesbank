package br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.spi;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.DadosBancarios;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.TipoChavePix;

public interface IChavePixConsulta {
  DadosBancarios resolver(TipoChavePix tipo, String chave);
}
