package br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.spi;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.BoletoIdentificador;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.CondicoesCobrancaBoleto;

public interface IRegistroCobrancaBoleto {
    CondicoesCobrancaBoleto consultarCondicoes(BoletoIdentificador boleto);

    void validarPagador(BoletoIdentificador boleto, String cliente);

    void validarBeneficiario(BoletoIdentificador boleto, String beneficiario);
}
