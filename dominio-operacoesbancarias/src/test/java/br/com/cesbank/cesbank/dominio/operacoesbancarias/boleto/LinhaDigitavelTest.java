package br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;

class LinhaDigitavelTest {
    // Exemplo do manual do Banco do Brasil, Anexo V.
    private static final String BARRAS = "00193373700000001000500940144816060680935031";
    private static final String LINHA = "00190500954014481606906809350314337370000000100";

    @Test
    void normalizaOsDoisFormatosEExtraiOValor() {
        var porCodigo = new LinhaDigitavel(BARRAS);
        var porLinha = new LinhaDigitavel("00190.50095 40144.816069 06809.350314 3 37370000000100");

        assertEquals(LINHA, porCodigo.toString());
        assertEquals(porCodigo, porLinha);
        assertEquals(BARRAS, porLinha.codigoBarras());
        assertEquals(new BigDecimal("1.00"), porLinha.valorNominal().orElseThrow());
    }

    @Test
    void recusaAdulteracaoEmCadaDigitoVerificador() {
        for (int posicao : new int[] {9, 20, 31, 32}) {
            String alterado = LINHA.substring(0, posicao) + '0' + LINHA.substring(posicao + 1);
            assertThrows(IllegalArgumentException.class, () -> new LinhaDigitavel(alterado));
        }
        String barrasAlterado = BARRAS.substring(0, 4) + '0' + BARRAS.substring(5);
        assertThrows(IllegalArgumentException.class, () -> new LinhaDigitavel(barrasAlterado));
    }

    @Test
    void resolveAFronteiraDosDoisCiclosUsandoORegistroDoTitulo() {
        var ultimo = new LinhaDigitavel("00195999900000001000500940144816060680935031");
        var reinicio = new LinhaDigitavel("00191100000000001000500940144816060680935031");
        var dataOriginal = LocalDate.of(2000, 7, 3);
        var dataAtual = LocalDate.of(2025, 2, 22);

        assertEquals(LocalDate.of(2025, 2, 21), ultimo.resolverVencimento(LocalDate.of(2025, 2, 21)));
        assertEquals(dataOriginal, reinicio.resolverVencimento(dataOriginal));
        assertEquals(dataAtual, reinicio.resolverVencimento(dataAtual));
        assertThrows(IllegalArgumentException.class, () -> reinicio.resolverVencimento(dataAtual.plusDays(1)));
    }

    @Test
    void usaORegistroQuandoOCodigoNaoInformaVencimentoOuValor() {
        var linha = new LinhaDigitavel("00192000000000000000500940144816060680935031");
        var vencimento = LocalDate.of(2026, 12, 1);

        assertEquals(vencimento, linha.resolverVencimento(vencimento));
        assertTrue(linha.valorNominal().isEmpty());
    }
}
