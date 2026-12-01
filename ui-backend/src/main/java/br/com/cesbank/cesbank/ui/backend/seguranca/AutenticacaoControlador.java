package br.com.cesbank.cesbank.ui.backend.seguranca;

import java.util.Objects;
import java.util.Optional;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.com.cesbank.cesbank.dominio.cartoes.compracartao.CompraCartaoServico;
import br.com.cesbank.cesbank.dominio.cartoes.fatura.FaturaServico;

import dev.sauloaraujo.d5.framework.dominio.spi.ISegurancaServico;
import dev.sauloaraujo.d5.framework.ui.Backend;
import dev.sauloaraujo.d5.framework.ui.seguranca.AutenticacaoControladorAbstrato;

@RestController
@RequestMapping(Backend.PREFIXO + "autenticacao")
public class AutenticacaoControlador extends AutenticacaoControladorAbstrato {
	private final CompraCartaoServico compraCartaoServico;
	private final FaturaServico faturaServico;

	public AutenticacaoControlador(ISegurancaServico segurancaServico, CompraCartaoServico compraCartaoServico,
			FaturaServico faturaServico) {
		super(segurancaServico);
		this.compraCartaoServico = Objects.requireNonNull(compraCartaoServico);
		this.faturaServico = Objects.requireNonNull(faturaServico);
	}

	@Override
	protected AutenticacaoRecurso recurso() {
		var compraCartao = compraCartaoServico.criarAutorizacoes(Optional.empty());
		var fatura = faturaServico.criarAutorizacoes(Optional.empty());
		return new AutenticacaoRecurso(segurancaServico.getUsuario(), compraCartao, fatura);
	}
}
