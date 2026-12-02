package br.com.cesbank.cesbank.dominio.identidadeacesso.dadoscliente.spi;

import br.com.cesbank.cesbank.dominio.identidadeacesso.dadoscliente.*;
import dev.sauloaraujo.d5.framework.dominio.spi.IAgregadoRepositorio;

public interface IDadosClienteRepositorio extends IAgregadoRepositorio<DadosClienteIdentificador, DadosCliente> {
  DadosCliente buscarPorCliente(String cliente);
}
