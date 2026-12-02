package br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.spi;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.BoletoIdentificador;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.PagamentoBoleto;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.PagamentoBoletoIdentificador;
import dev.sauloaraujo.d5.framework.dominio.spi.IAgregadoRepositorio;

public interface IPagamentoBoletoRepositorio extends IAgregadoRepositorio<PagamentoBoletoIdentificador, PagamentoBoleto> {
    boolean existePorBoleto(BoletoIdentificador boleto);
}
