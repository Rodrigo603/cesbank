package br.com.cesbank.cesbank.dominio.contestacoes.estorno;

import java.time.LocalDateTime;
import java.util.Objects;

import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.MotivoDevolucao;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.PrazosDevolucao;

/**
 * Estorno feito pelo sistema, sem ocorrência: devolve à conta de origem o valor debitado numa operação que
 * falhou, com o motivo de falha operacional (BE08) e o prazo de 48 horas da identificação (F012, RN009 e
 * RN010).
 */
public record EstornoAutomatico(FalhaOperacao falha, MotivoDevolucao motivo, PrazosDevolucao prazos,
		LocalDateTime efetivadoEm) {
	public static final MotivoDevolucao MOTIVO = MotivoDevolucao.BE08;

	public EstornoAutomatico {
		Objects.requireNonNull(falha);
		Objects.requireNonNull(motivo);
		Objects.requireNonNull(prazos);
		Objects.requireNonNull(efetivadoEm);
	}

	/** Efetivado até 48 horas depois de a falha ser identificada. */
	public boolean isDentroDoPrazo() {
		return !efetivadoEm.isAfter(prazos.efetivarAte());
	}
}
