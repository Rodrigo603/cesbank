package br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.spi;

import java.util.List;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.BoletoIdentificador;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.CondicoesCobrancaBoleto;

public interface IRegistroCobrancaBoleto {
    List<BoletoIdentificador> listarVinculados(String cliente);

    default List<BoletoIdentificador> listarComoBeneficiario(String cliente) {
        return List.of();
    }

    CondicoesCobrancaBoleto consultarCondicoes(BoletoIdentificador boleto);

    void validarPagador(BoletoIdentificador boleto, String cliente);

    void validarBeneficiario(BoletoIdentificador boleto, String beneficiario);
}
