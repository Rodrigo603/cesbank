package br.com.cesbank.cesbank.dominio.identidadeacesso.dadoscliente;

import dev.sauloaraujo.d5.framework.dominio.IIdentificador;
import dev.sauloaraujo.d5.framework.dominio.impl.ObjetoValorStringAbstrato;

public final class DadosClienteIdentificador extends ObjetoValorStringAbstrato
    implements IIdentificador {
  public DadosClienteIdentificador(String valor) { super(valor); }
}
