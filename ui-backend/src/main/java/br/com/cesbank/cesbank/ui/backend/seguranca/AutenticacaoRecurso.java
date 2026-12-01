package br.com.cesbank.cesbank.ui.backend.seguranca;

import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCredito;
import dev.sauloaraujo.d5.framework.dominio.impl.AgregadoAutorizacoes;
import dev.sauloaraujo.d5.framework.ui.seguranca.AutenticacaoRecursoAbstrato;

public class AutenticacaoRecurso extends AutenticacaoRecursoAbstrato {
	private final AgregadoAutorizacoes<CartaoCredito> cartaoCredito;

	public AutenticacaoRecurso(String usuario, AgregadoAutorizacoes<CartaoCredito> cartaoCredito) {
		super(usuario);
		this.cartaoCredito = cartaoCredito;
	}

	public AgregadoAutorizacoes<CartaoCredito> getCartaoCredito() {
		return cartaoCredito;
	}
}
