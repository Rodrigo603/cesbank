package br.com.cesbank.cesbank.dominio.contestacoes.contestacao;

import java.util.Objects;

import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.spi.IContaContestada;

/**
 * Observador que reflete a contestação de uma transação da conta nas operações bancárias: na abertura com
 * indício de fraude, retém o valor na conta que o recebeu; na decisão improcedente, libera esse valor (RN005).
 * A devolução da procedente é feita pela rotina de efetivação, dentro do prazo do motivo.
 */
public final class ContaObserver implements IContestacaoAlteradaObserver {
	private final IContaContestada conta;

	public ContaObserver(IContaContestada conta) {
		this.conta = Objects.requireNonNull(conta);
	}

	@Override
	public void observarContestacaoAlterada(ContestacaoAlterada evento) {
		Objects.requireNonNull(evento);
		if (evento.getObjeto().getTipo() != TipoObjetoContestado.TRANSACAO_CONTA
				|| evento.getTipo() != TipoAlteracaoContestacao.SITUACAO || evento.getBloqueio().isEmpty()) {
			return;
		}
		var transacao = evento.getObjeto().getReferencia();
		var valor = evento.getBloqueio().get().getValor();
		switch (evento.getSituacao()) {
		case ABERTA -> conta.bloquear(transacao, valor);
		case IMPROCEDENTE -> conta.liberar(transacao, valor);
		case EM_ANALISE, PROCEDENTE, ENCERRADA -> {
		}
		}
	}
}
