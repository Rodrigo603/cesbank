package br.com.cesbank.cesbank.dominio.contestacoes.diautil;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.MonthDay;
import java.util.Objects;
import java.util.Set;

/**
 * Dia útil é o que não cai em sábado, domingo ou feriado nacional (F012, RN006). Os feriados de data fixa
 * são os da lei federal; a Sexta-feira Santa é calculada a partir da Páscoa.
 */
public final class CalendarioDiasUteis {
	private static final Set<MonthDay> FERIADOS_FIXOS = Set.of(MonthDay.of(1, 1), MonthDay.of(4, 21),
			MonthDay.of(5, 1), MonthDay.of(9, 7), MonthDay.of(10, 12), MonthDay.of(11, 2), MonthDay.of(11, 15),
			MonthDay.of(11, 20), MonthDay.of(12, 25));

	public boolean isDiaUtil(LocalDate data) {
		Objects.requireNonNull(data);
		var diaDaSemana = data.getDayOfWeek();
		if (diaDaSemana == DayOfWeek.SATURDAY || diaDaSemana == DayOfWeek.SUNDAY) {
			return false;
		}
		return !FERIADOS_FIXOS.contains(MonthDay.from(data)) && !data.equals(calcularPascoa(data.getYear()).minusDays(2));
	}

	/** Os próximos dias úteis depois da data informada, um a um. */
	public DiasUteisIterator diasUteisDepoisDe(LocalDate data, int quantidade) {
		return new DiasUteisIterator(this, data, quantidade);
	}

	/** O dia útil que encerra um prazo de dias úteis contados depois da data informada. */
	public LocalDate somarDiasUteis(LocalDate data, int quantidade) {
		var iterador = diasUteisDepoisDe(data, quantidade);
		var ultimo = data;
		while (iterador.existeProximo()) {
			ultimo = iterador.proximo();
		}
		return ultimo;
	}

	/** Domingo de Páscoa pelo algoritmo de Meeus/Jones/Butcher (calendário gregoriano). */
	static LocalDate calcularPascoa(int ano) {
		var a = ano % 19;
		var b = ano / 100;
		var c = ano % 100;
		var d = b / 4;
		var e = b % 4;
		var f = (b + 8) / 25;
		var g = (b - f + 1) / 3;
		var h = (19 * a + b - d - g + 15) % 30;
		var i = c / 4;
		var k = c % 4;
		var l = (32 + 2 * e + 2 * i - h - k) % 7;
		var m = (a + 11 * h + 22 * l) / 451;
		var mes = (h + l - 7 * m + 114) / 31;
		var dia = (h + l - 7 * m + 114) % 31 + 1;
		return LocalDate.of(ano, mes, dia);
	}
}
