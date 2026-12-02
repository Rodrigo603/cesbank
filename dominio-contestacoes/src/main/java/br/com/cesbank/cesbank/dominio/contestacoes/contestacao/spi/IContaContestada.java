package br.com.cesbank.cesbank.dominio.contestacoes.contestacao.spi;

import java.math.BigDecimal;

import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.MotivoDevolucao;

/**
 * O que a contestação pede às operações bancárias (F002) sobre uma transação da conta, sem conhecer as
 * contas por dentro (F012, RN005 e RN008).
 */
public interface IContaContestada {
	/** Retém o valor na conta que recebeu a transação. */
	void bloquear(String transacao, BigDecimal valor);

	/** Devolve o valor retido ao saldo disponível da conta que recebeu a transação. */
	void liberar(String transacao, BigDecimal valor);

	/**
	 * Devolve ao pagador o valor decidido, numa nova movimentação ligada à original: libera o que estava
	 * bloqueado, debita a conta que recebeu, credita a de origem e marca a transação como devolvida.
	 */
	void devolver(String transacao, BigDecimal valor, MotivoDevolucao motivo, BigDecimal valorBloqueado);
}
