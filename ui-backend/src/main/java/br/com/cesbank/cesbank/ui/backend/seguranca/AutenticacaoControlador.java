package br.com.cesbank.cesbank.ui.backend.seguranca;

import java.util.Optional;

import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCreditoServico;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import dev.sauloaraujo.d5.framework.dominio.spi.ISegurancaServico;
import dev.sauloaraujo.d5.framework.ui.Backend;
import dev.sauloaraujo.d5.framework.ui.seguranca.AutenticacaoControladorAbstrato;

@RestController
@RequestMapping(Backend.PREFIXO + "autenticacao")
public class AutenticacaoControlador extends AutenticacaoControladorAbstrato {
	private final CartaoCreditoServico cartoes;

	public AutenticacaoControlador(ISegurancaServico segurancaServico, CartaoCreditoServico cartoes) {
		super(segurancaServico);
		this.cartoes = cartoes;
	}

	@Override
	protected AutenticacaoRecurso recurso() {
		return new AutenticacaoRecurso(segurancaServico.getUsuario(), cartoes.criarAutorizacoes(Optional.empty()));
	}
}
