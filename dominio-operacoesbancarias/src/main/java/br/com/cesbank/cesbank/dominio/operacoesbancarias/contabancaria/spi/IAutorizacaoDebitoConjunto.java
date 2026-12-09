package br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.spi;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.*;

/** Exige e consome o aceite de todos para este débito, na transação financeira. */
public interface IAutorizacaoDebitoConjunto {
  void autorizar(ContaBancaria conta, String referencia, Dinheiro valor);
}
