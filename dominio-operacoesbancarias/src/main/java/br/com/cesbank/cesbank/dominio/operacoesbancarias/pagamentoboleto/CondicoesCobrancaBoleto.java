package br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto;

import static java.util.Objects.requireNonNull;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

import org.apache.commons.lang3.Validate;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.Boleto;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.PagamentoBoleto.Valores;
import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;

/** Condições monetárias fornecidas pelo registro do título, em reais. */
public record CondicoesCobrancaBoleto(LocalDate ultimaDataAceita, BigDecimal multa,
        BigDecimal jurosPorDia, Optional<Desconto> desconto) implements IObjetoValor {
    public CondicoesCobrancaBoleto {
        requireNonNull(ultimaDataAceita);
        validarValor(multa);
        validarValor(jurosPorDia);
        requireNonNull(desconto);
    }

    public record Desconto(BigDecimal valor, LocalDate validoAte) implements IObjetoValor {
        public Desconto {
            validarValor(valor);
            requireNonNull(validoAte);
        }
    }

    public Valores calcular(Boleto boleto, LocalDate liquidacao, PoliticaLiquidacaoBoleto politica) {
        requireNonNull(boleto);
        requireNonNull(liquidacao);
        LocalDate vencimentoUtil = politica.primeiroDiaUtilEmOuApos(boleto.getVencimento());
        LocalDate limite = ultimaDataAceita.isBefore(vencimentoUtil) ? vencimentoUtil : ultimaDataAceita;
        Validate.validState(!liquidacao.isAfter(limite),
                "BoletoVencidoForaDoPrazo: solicite a segunda via do boleto.");

        long diasEmAtraso = ChronoUnit.DAYS.between(vencimentoUtil, liquidacao);
        if (diasEmAtraso > 0) {
            BigDecimal juros = jurosPorDia.multiply(BigDecimal.valueOf(diasEmAtraso)).setScale(2, RoundingMode.HALF_UP);
            return new Valores(boleto.getValorNominal(), multa, juros, BigDecimal.ZERO);
        }
        BigDecimal descontoAplicado = desconto.filter(d -> !liquidacao.isAfter(d.validoAte()))
                .map(Desconto::valor).orElse(BigDecimal.ZERO);
        return new Valores(boleto.getValorNominal(), BigDecimal.ZERO, BigDecimal.ZERO, descontoAplicado);
    }

    private static void validarValor(BigDecimal valor) {
        Validate.isTrue(requireNonNull(valor).signum() >= 0, "O encargo ou desconto deve ser não negativo.");
    }
}
