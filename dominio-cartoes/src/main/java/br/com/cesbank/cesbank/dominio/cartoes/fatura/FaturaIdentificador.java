package br.com.cesbank.cesbank.dominio.cartoes.fatura;

import org.apache.commons.lang3.Validate;

import dev.sauloaraujo.d5.framework.dominio.IIdentificador;
import dev.sauloaraujo.d5.framework.dominio.impl.ObjetoValorStringAbstrato;

public final class FaturaIdentificador extends ObjetoValorStringAbstrato implements IIdentificador {
	public FaturaIdentificador(String valor) {
		super(Validate.notBlank(valor, "Identificador da fatura em branco"));
	}
}
