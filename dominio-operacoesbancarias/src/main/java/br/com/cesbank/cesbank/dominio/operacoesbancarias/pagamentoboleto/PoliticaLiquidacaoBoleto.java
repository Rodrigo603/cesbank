package br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto;

import static java.util.Objects.requireNonNull;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.function.Predicate;

import org.apache.commons.lang3.Validate;

public final class PoliticaLiquidacaoBoleto {
    private static final ZoneId FUSO_BRASILIA = ZoneId.of("America/Sao_Paulo");
    private static final LocalTime HORARIO_CORTE = LocalTime.of(13, 30);

    private final ZoneId fuso;
    private final LocalTime horarioCorte;
    private final Predicate<LocalDate> diaUtil;

    public PoliticaLiquidacaoBoleto() {
        this(FUSO_BRASILIA, HORARIO_CORTE, CalendarioLiquidacaoBoleto::ehDiaUtil);
    }

    public PoliticaLiquidacaoBoleto(Predicate<LocalDate> diaUtil) {
        this(FUSO_BRASILIA, HORARIO_CORTE, diaUtil);
    }

    public PoliticaLiquidacaoBoleto(ZoneId fuso, LocalTime horarioCorte, Predicate<LocalDate> diaUtil) {
        this.fuso = requireNonNull(fuso);
        this.horarioCorte = requireNonNull(horarioCorte);
        this.diaUtil = requireNonNull(diaUtil);
    }

    public LocalDate dataLocal(Instant instante) {
        return requireNonNull(instante).atZone(fuso).toLocalDate();
    }

    public LocalDate dataLiquidacao(Instant confirmacao) {
        var momento = requireNonNull(confirmacao).atZone(fuso);
        LocalDate data = momento.toLocalDate();
        if (momento.toLocalTime().isAfter(horarioCorte)) {
            data = data.plusDays(1);
        }
        return primeiroDiaUtilEmOuApos(data);
    }

    public LocalDate primeiroDiaUtilEmOuApos(LocalDate data) {
        LocalDate dia = requireNonNull(data);
        for (int tentativa = 0; tentativa <= 366; tentativa++) {
            if (diaUtil.test(dia)) {
                return dia;
            }
            dia = dia.plusDays(1);
        }
        throw new IllegalStateException("Calendário não encontrou dia útil.");
    }

    public void validarAgendamento(LocalDate dataExecucao, LocalDate vencimento, Instant solicitacao) {
        requireNonNull(dataExecucao);
        requireNonNull(vencimento);
        Validate.isTrue(dataExecucao.isAfter(dataLocal(solicitacao)) && !dataExecucao.isAfter(vencimento),
                "O agendamento deve ser futuro e ocorrer até o vencimento.");
    }
}
