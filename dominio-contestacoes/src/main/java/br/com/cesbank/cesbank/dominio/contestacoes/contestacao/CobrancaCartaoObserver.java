package br.com.cesbank.cesbank.dominio.contestacoes.contestacao;

import java.math.BigDecimal;
import java.util.Objects;

import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.spi.ICobrancaCartao;

/**
 * Observador que reflete a contestação de uma compra na cobrança do cartão: na abertura, a compra sai da
 * cobrança; na decisão, volta à cobrança e, se procedente, recebe o crédito por estorno (RN008 e RN011).
 */
public final class CobrancaCartaoObserver implements IContestacaoAlteradaObserver {
	private final ICobrancaCartao cobranca;

	public CobrancaCartaoObserver(ICobrancaCartao cobranca) {
		this.cobranca = Objects.requireNonNull(cobranca);
	}

	@Override
	public void observarContestacaoAlterada(ContestacaoAlterada evento) {
		Objects.requireNonNull(evento);
		if (evento.getObjeto().getTipo() != TipoObjetoContestado.COMPRA_CARTAO
				|| evento.getTipo() != TipoAlteracaoContestacao.SITUACAO) {
			return;
		}
		var compra = evento.getObjeto().getReferencia();
		switch (evento.getSituacao()) {
		case ABERTA -> cobranca.suspender(compra, evento.getProtocolo());
		case PROCEDENTE -> cobranca.resolver(compra, evento.getProtocolo(), true,
				evento.getDevolucao().map(DevolucaoContestacao::getValor).orElse(BigDecimal.ZERO));
		case IMPROCEDENTE -> cobranca.resolver(compra, evento.getProtocolo(), false, BigDecimal.ZERO);
		case EM_ANALISE, ENCERRADA -> {
		}
		}
	}
}
