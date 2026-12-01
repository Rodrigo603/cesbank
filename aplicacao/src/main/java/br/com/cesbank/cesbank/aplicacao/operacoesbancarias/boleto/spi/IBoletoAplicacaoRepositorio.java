package br.com.cesbank.cesbank.aplicacao.operacoesbancarias.boleto.spi;

import br.com.cesbank.cesbank.aplicacao.operacoesbancarias.boleto.BoletoConsulta;
import br.com.cesbank.cesbank.aplicacao.operacoesbancarias.boleto.BoletoProjecao;
import dev.sauloaraujo.d5.framework.aplicacao.spi.IAgregadoAplicacaoRepositorio;

public interface IBoletoAplicacaoRepositorio extends IAgregadoAplicacaoRepositorio<BoletoProjecao, BoletoConsulta> {
}
