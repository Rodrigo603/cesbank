package br.com.cesbank.cesbank.aplicacao.cartoes.compracartao;

import dev.sauloaraujo.d5.framework.aplicacao.IOrdenacao;

public enum CompraCartaoOrdenacao implements IOrdenacao<CompraCartaoProjecao> {
	DATA_COMPRA, VALOR, ESTABELECIMENTO
}
