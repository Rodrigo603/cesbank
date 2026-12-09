package br.com.cesbank.cesbank.dominio.cartoes.cartaocredito;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;
import org.apache.commons.lang3.Validate;

public final class PoliticaCartao {
    private static final int DIAS_RELACIONAMENTO = 30;
    public static final BigDecimal TETO_APROXIMACAO = new BigDecimal("200.00");
    public static final int VALIDADE_MESES = 36;
    public static final int RESERVA_MINUTOS = 15;

    private PoliticaCartao() {}

    public record Perfil(LocalDate inicio, LocalDate nascimento, String ocupacao, BigDecimal rendaMensal,
            BigDecimal entradas, BigDecimal saidas, BigDecimal saldoMedio) implements IObjetoValor {}

    public record Decisao(boolean aprovada, BigDecimal limite, String criterio) implements IObjetoValor {}

    public static Decisao analisar(Perfil perfil, LocalDate hoje) {
        if (ChronoUnit.DAYS.between(perfil.inicio(), hoje) < DIAS_RELACIONAMENTO) {
            return recusar("São necessários pelo menos 30 dias de relacionamento.");
        }
        if (perfil.ocupacao().isBlank() || perfil.rendaMensal().signum() <= 0
                || perfil.entradas().compareTo(perfil.saidas()) <= 0 || perfil.saldoMedio().signum() <= 0) {
            return recusar("A qualificação e a movimentação não atendem à política de crédito.");
        }
        var faixa = perfil.saldoMedio().compareTo(new BigDecimal("2000.00")) >= 0 ? new BigDecimal("5000.00")
                : perfil.saldoMedio().compareTo(new BigDecimal("500.00")) >= 0 ? new BigDecimal("2000.00")
                : new BigDecimal("500.00");
        var limite = faixa.min(perfil.rendaMensal()).setScale(2, RoundingMode.DOWN);
        if (limite.signum() <= 0) {
            return recusar("O limite calculado é insuficiente para a emissão.");
        }
        return new Decisao(true, limite, "Teto da faixa R$ " + faixa + " e renda mensal R$ "
                + perfil.rendaMensal() + "; entradas R$ " + perfil.entradas() + "; saídas R$ "
                + perfil.saidas() + "; saldo médio R$ " + perfil.saldoMedio() + ".");
    }

    private static Decisao recusar(String motivo) {
        return new Decisao(false, BigDecimal.ZERO.setScale(2), motivo);
    }

    public static void validarSenha(String senha, LocalDate nascimento) {
        Validate.notNull(senha, "Informe a senha do cartão.");
        Validate.matchesPattern(senha, "[0-9]{4}", "A senha deve ter quatro dígitos.");
        Validate.isTrue(senha.chars().distinct().count() == 4, "A senha não pode repetir dígitos.");
        Validate.isTrue(!"0123456789".contains(senha) && !"9876543210".contains(senha),
                "A senha não pode ser uma sequência crescente ou decrescente.");
        Validate.isTrue(!nascimento.format(DateTimeFormatter.ofPattern("ddMMuuuu")).contains(senha)
                && !nascimento.format(DateTimeFormatter.BASIC_ISO_DATE).contains(senha),
                "A senha não pode usar a data de nascimento.");
    }
}
