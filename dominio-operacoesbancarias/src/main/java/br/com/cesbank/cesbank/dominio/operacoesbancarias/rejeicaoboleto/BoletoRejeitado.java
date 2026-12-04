package br.com.cesbank.cesbank.dominio.operacoesbancarias.rejeicaoboleto;

import static java.util.Objects.requireNonNull;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.BoletoIdentificador;

record BoletoRejeitado(BoletoIdentificador boleto, RejeicaoBoletoIdentificador rejeicao) {
    BoletoRejeitado {
        requireNonNull(boleto);
        requireNonNull(rejeicao);
    }
}
