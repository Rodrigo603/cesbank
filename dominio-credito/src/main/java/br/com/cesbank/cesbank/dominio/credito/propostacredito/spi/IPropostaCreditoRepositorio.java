package br.com.cesbank.cesbank.dominio.credito.propostacredito.spi;

import br.com.cesbank.cesbank.dominio.credito.propostacredito.*;
import dev.sauloaraujo.d5.framework.dominio.spi.IAgregadoRepositorio;

public interface IPropostaCreditoRepositorio
    extends IAgregadoRepositorio<PropostaCreditoIdentificador, PropostaCredito> {
  void bloquearCliente(String cliente);
}
