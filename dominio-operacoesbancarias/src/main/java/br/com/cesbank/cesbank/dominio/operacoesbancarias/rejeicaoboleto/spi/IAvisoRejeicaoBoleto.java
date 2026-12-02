package br.com.cesbank.cesbank.dominio.operacoesbancarias.rejeicaoboleto.spi;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.BoletoIdentificador;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.rejeicaoboleto.RejeicaoBoletoIdentificador;

public interface IAvisoRejeicaoBoleto {
    /** Registra o aviso para entrega somente após a confirmação da rejeição. */
    void registrarAvisoAoBeneficiario(BoletoIdentificador boleto, RejeicaoBoletoIdentificador rejeicao);
}
