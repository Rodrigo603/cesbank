package br.com.cesbank.cesbank.aplicacao.investimentos.produtoinvestimento.spi;

import br.com.cesbank.cesbank.aplicacao.investimentos.produtoinvestimento.*;
import dev.sauloaraujo.d5.framework.aplicacao.IOrdenacao;
import dev.sauloaraujo.d5.framework.aplicacao.spi.IAgregadoAplicacaoRepositorio;

public interface IProdutoInvestimentoAplicacaoRepositorio
    extends IAgregadoAplicacaoRepositorio<
        ProdutoInvestimentoProjecao, ProdutoInvestimentoConsulta> {
  enum Ordenacao implements IOrdenacao<ProdutoInvestimentoProjecao> {
    NOME
  }
}
