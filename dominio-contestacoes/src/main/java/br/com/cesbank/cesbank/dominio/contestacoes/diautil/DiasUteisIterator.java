package br.com.cesbank.cesbank.dominio.contestacoes.diautil;

import java.time.LocalDate;
import java.util.NoSuchElementException;
import java.util.Objects;

import org.apache.commons.lang3.Validate;

/**
 * Iterator sobre os próximos dias úteis depois de uma data, como o iterador da lista ligada da aula: quem
 * percorre só usa existeProximo e proximo, sem saber como fins de semana e feriados são pulados (F012,
 * RN006).
 */
public final class DiasUteisIterator {
	private final CalendarioDiasUteis calendario;
	private final int quantidade;
	private LocalDate atual;
	private int percorridos;

	DiasUteisIterator(CalendarioDiasUteis calendario, LocalDate inicio, int quantidade) {
		this.calendario = Objects.requireNonNull(calendario);
		this.atual = Objects.requireNonNull(inicio);
		Validate.isTrue(quantidade >= 0, "A quantidade de dias úteis não pode ser negativa");
		this.quantidade = quantidade;
	}

	public boolean existeProximo() {
		return percorridos < quantidade;
	}

	public LocalDate proximo() {
		if (!existeProximo()) {
			throw new NoSuchElementException("Não há mais dias úteis a percorrer");
		}
		do {
			atual = atual.plusDays(1);
		} while (!calendario.isDiaUtil(atual));
		percorridos++;
		return atual;
	}
}
