package br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto;

import static java.util.Objects.requireNonNull;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.MonthDay;
import java.util.Set;

final class CalendarioLiquidacaoBoleto {
    private static final Set<MonthDay> FERIADOS_FIXOS = Set.of(
            MonthDay.of(1, 1), MonthDay.of(4, 21), MonthDay.of(5, 1), MonthDay.of(9, 7),
            MonthDay.of(10, 12), MonthDay.of(11, 2), MonthDay.of(11, 15), MonthDay.of(12, 25));

    private CalendarioLiquidacaoBoleto() {
    }

    static boolean ehDiaUtil(LocalDate data) {
        requireNonNull(data);
        MonthDay dia = MonthDay.from(data);
        if (data.getDayOfWeek() == DayOfWeek.SATURDAY || data.getDayOfWeek() == DayOfWeek.SUNDAY
                || FERIADOS_FIXOS.contains(dia)
                || (data.getYear() >= 2024 && dia.equals(MonthDay.of(11, 20)))) {
            return false;
        }
        LocalDate pascoa = calcularPascoa(data.getYear());
        return !data.equals(pascoa.minusDays(48)) && !data.equals(pascoa.minusDays(47))
                && !data.equals(pascoa.minusDays(2)) && !data.equals(pascoa.plusDays(60));
    }

    private static LocalDate calcularPascoa(int ano) {
        // Computus gregoriano (Meeus/Jones/Butcher).
        int cicloLunar = ano % 19;
        int seculo = ano / 100;
        int anoNoSeculo = ano % 100;
        int correcaoSolar = (seculo + 8) / 25;
        int correcaoLunar = (seculo - correcaoSolar + 1) / 3;
        int epacta = (19 * cicloLunar + seculo - seculo / 4 - correcaoLunar + 15) % 30;
        int domingo = (32 + 2 * (seculo % 4) + 2 * (anoNoSeculo / 4) - epacta - anoNoSeculo % 4) % 7;
        int correcaoDomingo = (cicloLunar + 11 * epacta + 22 * domingo) / 451;
        int resultado = epacta + domingo - 7 * correcaoDomingo + 114;
        return LocalDate.of(ano, resultado / 31, resultado % 31 + 1);
    }
}
