package br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto;

import static java.util.Objects.requireNonNull;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.apache.commons.lang3.Validate;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.Boleto;

public record ComprovanteBoleto(String codigoAutenticacao, String linhaDigitavel, BigDecimal valorNominal,
        BigDecimal multa, BigDecimal juros, BigDecimal desconto, BigDecimal valorPago, LocalDate dataLiquidacao) {
    public static ComprovanteBoleto emitir(Boleto boleto, PagamentoBoleto pagamento) {
        requireNonNull(boleto);
        requireNonNull(pagamento);
        Validate.isTrue(boleto.getIdentificador().orElseThrow().equals(pagamento.getBoleto()),
                "O pagamento pertence a outro boleto.");
        var valores = pagamento.getValores();
        return new ComprovanteBoleto(pagamento.getCodigoAutenticacao(), boleto.getLinhaDigitavel(), valores.nominal(),
                valores.multa(), valores.juros(), valores.desconto(), valores.total(), pagamento.getDataLiquidacao());
    }
}
