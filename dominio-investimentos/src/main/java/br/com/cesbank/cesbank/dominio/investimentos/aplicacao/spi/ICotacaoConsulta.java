package br.com.cesbank.cesbank.dominio.investimentos.aplicacao.spi;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.Dinheiro;

public interface ICotacaoConsulta {
  Dinheiro cotacao(String codigoNegociacao);

  Dinheiro corretagem();
}
