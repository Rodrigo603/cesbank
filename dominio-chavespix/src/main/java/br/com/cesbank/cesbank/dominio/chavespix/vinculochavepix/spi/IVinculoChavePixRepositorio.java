package br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix.spi;

import br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix.*;
import dev.sauloaraujo.d5.framework.dominio.spi.IAgregadoRepositorio;
import java.util.List;

public interface IVinculoChavePixRepositorio
    extends IAgregadoRepositorio<VinculoChavePixIdentificador, VinculoChavePix> {
  void bloquearPorConta(String conta);
  boolean existeVigentePorChave(ChavePix chave);
  int contarAtivosPorConta(String conta);
  List<VinculoChavePixIdentificador> daConta(String cliente, String conta);
}