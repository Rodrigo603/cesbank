package br.com.cesbank.cesbank.aplicacao.investimentos.produtoinvestimento;

import br.com.cesbank.cesbank.aplicacao.investimentos.produtoinvestimento.spi.IProdutoInvestimentoAplicacaoRepositorio;
import br.com.cesbank.cesbank.dominio.investimentos.produtoinvestimento.*;
import dev.sauloaraujo.d5.framework.aplicacao.impl.AgregadoAplicacaoServicoAbstrato;
import dev.sauloaraujo.d5.framework.dominio.impl.AgregadoAutorizacoes;

public final class ProdutoInvestimentoAplicacaoServico
    extends AgregadoAplicacaoServicoAbstrato<
        ProdutoInvestimentoIdentificador,
        ProdutoInvestimento,
        AgregadoAutorizacoes<ProdutoInvestimento>,
        ProdutoInvestimentoProjecao,
        ProdutoInvestimentoConsulta> {
  public ProdutoInvestimentoAplicacaoServico(
      IProdutoInvestimentoAplicacaoRepositorio repositorio, ProdutoInvestimentoServico dominio) {
    super(repositorio, dominio);
  }
}
