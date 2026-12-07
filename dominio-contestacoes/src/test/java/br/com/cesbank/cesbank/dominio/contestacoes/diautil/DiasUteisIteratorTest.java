package br.com.cesbank.cesbank.dominio.contestacoes.diautil;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;

import org.junit.jupiter.api.Test;

/** O padrão Iterator nos dias úteis do prazo da contestação (F012, RN006). */
class DiasUteisIteratorTest {
	private final CalendarioDiasUteis calendario = new CalendarioDiasUteis();

	private List<LocalDate> percorrer(DiasUteisIterator iterador) {
		var dias = new ArrayList<LocalDate>();
		while (iterador.existeProximo()) {
			dias.add(iterador.proximo());
		}
		return dias;
	}

	@Test
	void pulaFimDeSemanaEFeriadoNacional() {
		// 13/11/2026 é sexta; 20/11 (Consciência Negra) cai numa sexta.
		var dias = percorrer(calendario.diasUteisDepoisDe(LocalDate.of(2026, 11, 13), 5));

		assertEquals(List.of(LocalDate.of(2026, 11, 16), LocalDate.of(2026, 11, 17), LocalDate.of(2026, 11, 18),
				LocalDate.of(2026, 11, 19), LocalDate.of(2026, 11, 23)), dias);
	}

	@Test
	void pulaASextaFeiraSantaCalculadaPelaPascoa() {
		assertEquals(LocalDate.of(2026, 4, 5), CalendarioDiasUteis.calcularPascoa(2026));
		assertEquals(LocalDate.of(2027, 3, 28), CalendarioDiasUteis.calcularPascoa(2027));

		var iterador = calendario.diasUteisDepoisDe(LocalDate.of(2027, 3, 25), 1);

		assertEquals(LocalDate.of(2027, 3, 29), iterador.proximo());
	}

	@Test
	void carnavalContaComoDiaUtil() {
		var iterador = calendario.diasUteisDepoisDe(LocalDate.of(2027, 2, 8), 1);

		assertEquals(LocalDate.of(2027, 2, 9), iterador.proximo());
	}

	@Test
	void entregaUmDiaPorVezEAcabaNaQuantidadePedida() {
		var iterador = calendario.diasUteisDepoisDe(LocalDate.of(2026, 12, 24), 3);

		assertTrue(iterador.existeProximo());
		assertEquals(LocalDate.of(2026, 12, 28), iterador.proximo());
		assertEquals(LocalDate.of(2026, 12, 29), iterador.proximo());
		assertEquals(LocalDate.of(2026, 12, 30), iterador.proximo());
		assertFalse(iterador.existeProximo());
		assertThrows(NoSuchElementException.class, iterador::proximo);
	}

	@Test
	void iteradoresDoMesmoCalendarioSaoIndependentes() {
		var primeiro = calendario.diasUteisDepoisDe(LocalDate.of(2026, 11, 13), 2);
		var segundo = calendario.diasUteisDepoisDe(LocalDate.of(2026, 11, 13), 2);

		primeiro.proximo();
		primeiro.proximo();

		assertFalse(primeiro.existeProximo());
		assertEquals(LocalDate.of(2026, 11, 16), segundo.proximo());
	}

	@Test
	void semDiasParaPercorrerOPrazoEAPropriaData() {
		var data = LocalDate.of(2026, 11, 13);

		assertFalse(calendario.diasUteisDepoisDe(data, 0).existeProximo());
		assertEquals(data, calendario.somarDiasUteis(data, 0));
		assertThrows(IllegalArgumentException.class, () -> calendario.diasUteisDepoisDe(data, -1));
	}

	@Test
	void oPrazoDeDezDiasUteisEOUltimoDiaPercorrido() {
		assertEquals(LocalDate.of(2026, 11, 30), calendario.somarDiasUteis(LocalDate.of(2026, 11, 13), 10));
	}
}
