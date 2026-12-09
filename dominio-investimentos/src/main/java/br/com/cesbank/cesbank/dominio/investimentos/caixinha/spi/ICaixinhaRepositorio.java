package br.com.cesbank.cesbank.dominio.investimentos.caixinha.spi;

import br.com.cesbank.cesbank.dominio.investimentos.caixinha.*;
import dev.sauloaraujo.d5.framework.dominio.spi.IAgregadoRepositorio;
import java.util.List;

public interface ICaixinhaRepositorio extends IAgregadoRepositorio<CaixinhaIdentificador, Caixinha> {
  void bloquear(CaixinhaIdentificador identificador);

  List<CaixinhaIdentificador> identificarAtivas();

  List<CaixinhaIdentificador> identificarPorCliente(String cliente);

  long contarAtivasPorCliente(String cliente);
}
