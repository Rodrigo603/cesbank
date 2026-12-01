package br.com.cesbank.cesbank.dominio.cartoes.fatura;

import java.util.Objects;
import java.util.Set;

/** Situação da fatura e as transições previstas entre elas (F011, RN011). */
public enum SituacaoFatura {
	ABERTA, FECHADA, PAGA, PAGA_PARCIALMENTE, EM_ATRASO;

	public boolean podeMudarPara(SituacaoFatura nova) {
		Objects.requireNonNull(nova);
		var permitidas = switch (this) {
		case ABERTA -> Set.of(FECHADA);
		case FECHADA -> Set.of(PAGA, PAGA_PARCIALMENTE, EM_ATRASO);
		case EM_ATRASO -> Set.of(PAGA, PAGA_PARCIALMENTE);
		case PAGA_PARCIALMENTE -> Set.of(PAGA);
		case PAGA -> Set.<SituacaoFatura>of();
		};
		return permitidas.contains(nova);
	}
}
