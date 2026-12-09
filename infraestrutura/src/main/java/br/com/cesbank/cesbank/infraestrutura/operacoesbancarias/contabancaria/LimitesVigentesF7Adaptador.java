package br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.contabancaria;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.spi.ILimitesVigentesConsulta;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.limitesconta.ClienteLimites;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.limitesconta.LimitesConta;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.limitesconta.spi.ILimitesContaRepositorio;
import java.time.LocalDateTime;
import java.util.*;
import org.springframework.stereotype.Component;

@Component
public class LimitesVigentesF7Adaptador implements ILimitesVigentesConsulta {
  private final ILimitesContaRepositorio limites;

  public LimitesVigentesF7Adaptador(ILimitesContaRepositorio limites) {
    this.limites = Objects.requireNonNull(limites);
  }

  @Override
  public Optional<LimitesTransferencia> consultar(ContaBancaria conta) {
    Objects.requireNonNull(conta);
    if (conta.getIdentificador().isEmpty()) return Optional.empty();
    LimitesConta registro;
    try {
      registro = limites.buscarPorConta(conta.getIdentificador().orElseThrow());
    } catch (NoSuchElementException erro) {
      return Optional.empty();
    }
    if (!registro.getCliente().equals(new ClienteLimites(conta.getCliente())))
      return Optional.empty();
    registro.efetivar(LocalDateTime.now());
    var vigentes = registro.getValoresVigentes();
    return Optional.of(
        LimitesTransferencia.limitadosAosTetos(
            vigentes.diario().valor(), vigentes.porTransacao().valor(), vigentes.noturno().valor()));
  }
}
