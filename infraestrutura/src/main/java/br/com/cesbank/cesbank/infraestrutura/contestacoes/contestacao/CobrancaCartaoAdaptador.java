package br.com.cesbank.cesbank.infraestrutura.contestacoes.contestacao;

import java.math.BigDecimal;
import java.util.Objects;

import org.springframework.stereotype.Component;

import br.com.cesbank.cesbank.dominio.cartoes.compracartao.CompraCartaoIdentificador;
import br.com.cesbank.cesbank.dominio.cartoes.fatura.FaturaServico;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.Protocolo;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.spi.ICobrancaCartao;

/** Leva o pedido da contestação (F012) para a cobrança do cartão (F011). */
@Component
public class CobrancaCartaoAdaptador implements ICobrancaCartao {
	private final FaturaServico faturaServico;

	public CobrancaCartaoAdaptador(FaturaServico faturaServico) {
		this.faturaServico = Objects.requireNonNull(faturaServico);
	}

	@Override
	public void suspender(String compra, Protocolo protocolo) {
		faturaServico.suspenderCobrancaPorContestacao(new CompraCartaoIdentificador(compra), protocolo.toString());
	}

	@Override
	public void resolver(String compra, Protocolo protocolo, boolean procedente, BigDecimal valorDevolvido) {
		faturaServico.resolverContestacao(new CompraCartaoIdentificador(compra), protocolo.toString(), procedente,
				valorDevolvido);
	}
}
