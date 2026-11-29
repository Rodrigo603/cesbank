package br.com.cesbank.cesbank.dominio.cartoes.autorizacaocompra;

import dev.sauloaraujo.d5.framework.dominio.IIdentificador;
import dev.sauloaraujo.d5.framework.dominio.impl.ObjetoValorRegexAbstrato;

public final class AutorizacaoCompraIdentificador extends ObjetoValorRegexAbstrato implements IIdentificador {
    public static final int TAMANHO = 36;
    private static final String FORMATO_UUID = "[a-f0-9]{8}-[a-f0-9]{4}-[a-f0-9]{4}-[a-f0-9]{4}-[a-f0-9]{12}";

    public AutorizacaoCompraIdentificador(String valor) {
        super(valor, FORMATO_UUID, "Identificador inválido: %s");
    }
}
