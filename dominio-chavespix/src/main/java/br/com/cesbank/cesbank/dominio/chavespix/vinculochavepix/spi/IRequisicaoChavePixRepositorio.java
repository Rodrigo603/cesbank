package br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix.spi;

import br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix.*;
import dev.sauloaraujo.d5.framework.dominio.spi.IAgregadoRepositorio;

public interface IRequisicaoChavePixRepositorio
    extends IAgregadoRepositorio<RequisicaoChavePixIdentificador, RequisicaoChavePix> {
  void bloquearRequestId(String requestId);
  void bloquear(RequisicaoChavePixIdentificador identificador);
}