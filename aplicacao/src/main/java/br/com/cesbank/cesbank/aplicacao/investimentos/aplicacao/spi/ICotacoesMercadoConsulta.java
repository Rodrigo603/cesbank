package br.com.cesbank.cesbank.aplicacao.investimentos.aplicacao.spi;

import br.com.cesbank.cesbank.aplicacao.investimentos.aplicacao.PainelMercado;

public interface ICotacoesMercadoConsulta {
  PainelMercado.Cotacao detalhar(String codigoNegociacao);
}
