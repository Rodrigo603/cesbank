package br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.spi;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.Boleto;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.BoletoIdentificador;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.LinhaDigitavel;
import dev.sauloaraujo.d5.framework.dominio.spi.IAgregadoRepositorio;

public interface IBoletoRepositorio extends IAgregadoRepositorio<BoletoIdentificador, Boleto> {
    Boleto buscarPorLinhaDigitavel(LinhaDigitavel linhaDigitavel);

    /** Mantém o título bloqueado até o fim da transação de pagamento ou rejeição. */
    Boleto bloquearPorIdentificador(BoletoIdentificador identificador);
}
