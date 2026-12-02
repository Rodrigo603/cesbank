package br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.Boleto;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.BoletoIdentificador;

class PoliticaLiquidacaoBoletoTest {
    private final PoliticaLiquidacaoBoleto politica = new PoliticaLiquidacaoBoleto();

    @Test
    void pulaFimDeSemanaEOCarnavalSomenteDepoisDoCorte() {
        var limite = Instant.parse("2026-02-13T16:30:00Z");

        assertEquals(LocalDate.of(2026, 2, 13), politica.dataLiquidacao(limite));
        assertEquals(LocalDate.of(2026, 2, 18), politica.dataLiquidacao(limite.plusSeconds(1)));
        assertEquals(LocalDate.of(2026, 6, 5), politica.primeiroDiaUtilEmOuApos(LocalDate.of(2026, 6, 4)));
    }

    @Test
    void cobraEncargosSomenteAposOPrimeiroDiaUtilDoVencimento() {
        var vencimento = LocalDate.of(2026, 6, 7);
        var nominal = new BigDecimal("100.00");
        var identificador = new BoletoIdentificador("9e7c0d9f-a378-40de-bac8-c75f17510026");
        var boleto = new Boleto(identificador, "00192000000000000000500940144816060680935031",
                "Beneficiário", nominal, vencimento);
        var condicoes = new CondicoesCobrancaBoleto(vencimento.plusDays(3),
                new BigDecimal("2.00"), new BigDecimal("0.30"), Optional.empty());

        assertEquals(nominal, condicoes.calcular(boleto, vencimento.plusDays(1), politica).total());
        assertEquals(new BigDecimal("102.30"), condicoes.calcular(boleto, vencimento.plusDays(2), politica).total());
        assertThrows(IllegalStateException.class, () -> condicoes.calcular(boleto, vencimento.plusDays(4), politica));
    }
}
