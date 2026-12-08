package br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.spi;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.*;
import java.util.Optional;

public interface ILimitesVigentesConsulta {
  Optional<LimitesTransferencia> consultar(ContaBancaria conta);
}
