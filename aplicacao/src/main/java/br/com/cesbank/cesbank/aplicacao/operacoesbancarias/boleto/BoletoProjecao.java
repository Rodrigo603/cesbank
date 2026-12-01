package br.com.cesbank.cesbank.aplicacao.operacoesbancarias.boleto;

import java.time.LocalDate;

import org.jspecify.annotations.Nullable;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.Boleto;
import dev.sauloaraujo.d5.framework.aplicacao.IProjecao;

public record BoletoProjecao(String identificador, String linhaDigitavel, String beneficiario, String valorNominal,
        LocalDate vencimento, String situacao, @Nullable String rejeicao) implements IProjecao<Boleto> {
}
