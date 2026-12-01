package br.com.cesbank.cesbank.dominio.contestacoes.contestacao;

import java.util.Objects;

import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.spi.ICobrancaCartao;

/**
 * Observador que reflete a contestação de uma compra na cobrança do cartão: na abertura, a compra sai da
 * cobrança até a decisão (RN011).
 */
public final class CobrancaCartaoObserver implements IContestacaoAlteradaObserver {
	private final ICobrancaCartao cobranca;

	public CobrancaCartaoObserver(ICobrancaCartao cobranca) {
		this.cobranca = Objects.requireNonNull(cobranca);
	}

	@Override
	public void observarContestacaoAlterada(ContestacaoAlterada evento) {
		Objects.requireNonNull(evento);
		if (evento.getObjeto().getTipo() != TipoObjetoContestado.COMPRA_CARTAO) {
			return;
		}
		if (evento.getSituacao() == SituacaoContestacao.ABERTA) {
			cobranca.suspender(evento.getObjeto().getReferencia(), evento.getProtocolo());
		}
	}
}
