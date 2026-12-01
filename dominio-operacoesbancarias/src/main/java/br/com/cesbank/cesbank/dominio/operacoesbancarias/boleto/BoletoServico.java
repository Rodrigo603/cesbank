package br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto;

import static java.util.Objects.requireNonNull;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.spi.IBoletoRepositorio;

public final class BoletoServico {
    private final IBoletoRepositorio boletos;

    public BoletoServico(IBoletoRepositorio boletos) {
        this.boletos = requireNonNull(boletos);
    }

    public Boleto consultarPorCodigo(String codigo) {
        return boletos.buscarPorLinhaDigitavel(new LinhaDigitavel(codigo));
    }
}
