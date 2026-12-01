package br.com.cesbank.cesbank.dominio.cartoes.compracartao;

import org.apache.commons.lang3.Validate;

import dev.sauloaraujo.d5.framework.dominio.IIdentificador;
import dev.sauloaraujo.d5.framework.dominio.impl.ObjetoValorStringAbstrato;

public final class CompraCartaoIdentificador extends ObjetoValorStringAbstrato implements IIdentificador {
	public CompraCartaoIdentificador(String valor) {
		super(Validate.notBlank(valor, "Identificador da compra em branco"));
	}
}
