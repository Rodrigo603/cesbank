package br.com.cesbank.cesbank.aplicacao.operacoesbancarias.boleto;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.jspecify.annotations.Nullable;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.Boleto;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.rejeicaoboleto.RejeicaoBoleto.Situacao;
import dev.sauloaraujo.d5.framework.aplicacao.IProjecao;

public record BoletoProjecao(String identificador, String linhaDigitavel, String beneficiario, String valorNominal,
        LocalDate vencimento, String situacao, @Nullable String rejeicao) implements IProjecao<Boleto> {
    public BoletoProjecao(String identificador, String linhaDigitavel, String beneficiario, BigDecimal valorNominal,
            LocalDate vencimento, @Nullable Situacao situacaoRejeicao, @Nullable String rejeicao) {
        this(identificador, linhaDigitavel, beneficiario, valorNominal.toPlainString(), vencimento,
                situacaoRejeicao == null ? "EM_ABERTO"
                        : situacaoRejeicao == Situacao.RECORRIDA ? "REJEITADO_RECORRIDO" : "REJEITADO",
                situacaoRejeicao == Situacao.RECORRIDA ? rejeicao : null);
    }
}
