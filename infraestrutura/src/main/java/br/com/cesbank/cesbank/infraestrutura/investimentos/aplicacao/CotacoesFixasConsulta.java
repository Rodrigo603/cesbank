package br.com.cesbank.cesbank.infraestrutura.investimentos.aplicacao;

import br.com.cesbank.cesbank.dominio.investimentos.aplicacao.spi.ICotacaoConsulta;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.Dinheiro;
import java.util.*;
import org.springframework.stereotype.Component;

@Component
public class CotacoesFixasConsulta implements ICotacaoConsulta {
  public static final Dinheiro CORRETAGEM = Dinheiro.reais("4.90");
  public static final Map<String, Dinheiro> COTACOES =
      Map.of(
          "PETR4", Dinheiro.reais("38.50"),
          "VALE3", Dinheiro.reais("61.20"),
          "ITUB4", Dinheiro.reais("33.10"),
          "BBAS3", Dinheiro.reais("27.80"),
          "WEGE3", Dinheiro.reais("52.40"));

  @Override
  public Dinheiro cotacao(String codigoNegociacao) {
    Objects.requireNonNull(codigoNegociacao);
    var cotacao = COTACOES.get(codigoNegociacao);
    if (cotacao == null)
      throw new NoSuchElementException("Cotação indisponível para " + codigoNegociacao);
    return cotacao;
  }

  @Override
  public Dinheiro corretagem() {
    return CORRETAGEM;
  }
}
