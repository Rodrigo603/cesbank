package br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.contabancaria;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.limitesconta.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.limitesconta.spi.ILimitesContaRepositorio;
import java.util.*;

final class LimitesContaIniciais {
  private LimitesContaIniciais() {}

  static void garantir(ILimitesContaRepositorio repositorio, ContaBancaria conta, Dinheiro saque) {
    Objects.requireNonNull(repositorio);
    Objects.requireNonNull(conta);
    Objects.requireNonNull(saque);
    var id = conta.getIdentificador().orElseThrow();
    try {
      repositorio.buscarPorConta(id);
      return;
    } catch (NoSuchElementException erro) {
      var limites = conta.getLimites();
      repositorio.incluir(
          new LimitesConta(
              Optional.empty(),
              id,
              new ClienteLimites(conta.getCliente()),
              new ValoresLimites(limites.diario(), limites.porTransacao(), limites.noturno(), saque),
              List.of()));
    }
  }
}
