package br.com.cesbank.cesbank.dominio.operacoesbancarias.rejeicaoboleto.spi;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.rejeicaoboleto.RejeicaoBoleto;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.rejeicaoboleto.RejeicaoBoletoIdentificador;
import dev.sauloaraujo.d5.framework.dominio.spi.IAgregadoRepositorio;

public interface IRejeicaoBoletoRepositorio extends IAgregadoRepositorio<RejeicaoBoletoIdentificador, RejeicaoBoleto> {
}
