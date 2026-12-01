package br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto;

import static java.util.Objects.requireNonNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import org.apache.commons.lang3.Validate;

import dev.sauloaraujo.d5.framework.dominio.impl.ObjetoValorStringAbstrato;

/** Representação canônica dos boletos bancários de cobrança em reais. */
public final class LinhaDigitavel extends ObjetoValorStringAbstrato {
    public static final int TAMANHO = 47;
    private static final LocalDate BASE_ORIGINAL = LocalDate.of(1997, 10, 7);
    private static final LocalDate REINICIO = LocalDate.of(2025, 2, 22);
    private static final int PRIMEIRO_FATOR = 1000;

    public LinhaDigitavel(String codigo) {
        super(normalizar(codigo));
    }

    public String codigoBarras() {
        return converterEmBarras(toString());
    }

    public Optional<BigDecimal> valorNominal() {
        long centavos = Long.parseLong(toString().substring(37));
        return centavos == 0 ? Optional.empty() : Optional.of(BigDecimal.valueOf(centavos, 2));
    }

    public LocalDate resolverVencimento(LocalDate vencimentoRegistrado) {
        requireNonNull(vencimentoRegistrado);
        int fator = Integer.parseInt(toString().substring(33, 37));
        if (fator == 0) {
            return vencimentoRegistrado;
        }
        LocalDate original = BASE_ORIGINAL.plusDays(fator);
        LocalDate atual = REINICIO.plusDays(fator - PRIMEIRO_FATOR);
        Validate.isTrue(fator >= PRIMEIRO_FATOR
                && (vencimentoRegistrado.equals(atual) || vencimentoRegistrado.equals(original)),
                "BoletoInvalido: fator incompatível com o vencimento registrado.");
        return vencimentoRegistrado.isBefore(REINICIO) ? original : atual;
    }

    private static String normalizar(String codigo) {
        String digitos = requireNonNull(codigo).replaceAll("[.\\s]", "");
        Validate.matchesPattern(digitos, "[0-9]{44}|[0-9]{47}",
                "BoletoInvalido: informe um código de 44 ou 47 dígitos.");
        boolean linhaDigitavel = digitos.length() == TAMANHO;
        if (linhaDigitavel) {
            validarCampo(digitos, 0, 9);
            validarCampo(digitos, 10, 20);
            validarCampo(digitos, 21, 31);
        }
        String barras = linhaDigitavel ? converterEmBarras(digitos) : digitos;
        Validate.isTrue(barras.charAt(3) == '9',
                "BoletoInvalido: informe um boleto bancário de cobrança em reais.");
        Validate.isTrue(digitoGeral(barras) == digito(barras, 4),
                "BoletoInvalido: dígito verificador geral incorreto.");
        return linhaDigitavel ? digitos : converterEmLinha(barras);
    }

    private static void validarCampo(String linha, int inicio, int posicaoVerificador) {
        String campo = linha.substring(inicio, posicaoVerificador);
        Validate.isTrue(moduloDez(campo) == digito(linha, posicaoVerificador),
                "BoletoInvalido: dígito verificador de campo incorreto.");
    }

    private static String converterEmBarras(String linha) {
        return linha.substring(0, 4) + linha.substring(32, 47) + linha.substring(4, 9)
                + linha.substring(10, 20) + linha.substring(21, 31);
    }

    private static String converterEmLinha(String barras) {
        String primeiro = barras.substring(0, 4) + barras.substring(19, 24);
        String segundo = barras.substring(24, 34);
        String terceiro = barras.substring(34, 44);
        return primeiro + moduloDez(primeiro) + segundo + moduloDez(segundo)
                + terceiro + moduloDez(terceiro) + barras.substring(4, 19);
    }

    private static int moduloDez(String campo) {
        int soma = 0;
        int peso = 2;
        for (int posicao = campo.length() - 1; posicao >= 0; posicao--) {
            int produto = digito(campo, posicao) * peso;
            soma += produto / 10 + produto % 10;
            peso = 3 - peso;
        }
        return (10 - soma % 10) % 10;
    }

    private static int digitoGeral(String barras) {
        int soma = 0;
        int peso = 2;
        for (int posicao = barras.length() - 1; posicao >= 0; posicao--) {
            if (posicao == 4) {
                continue;
            }
            soma += digito(barras, posicao) * peso;
            peso = peso == 9 ? 2 : peso + 1;
        }
        int resultado = 11 - soma % 11;
        return resultado >= 10 ? 1 : resultado;
    }

    private static int digito(String valor, int posicao) {
        return valor.charAt(posicao) - '0';
    }
}
