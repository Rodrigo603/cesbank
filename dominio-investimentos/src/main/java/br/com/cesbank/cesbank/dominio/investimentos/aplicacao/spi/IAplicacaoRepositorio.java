package br.com.cesbank.cesbank.dominio.investimentos.aplicacao.spi;

import br.com.cesbank.cesbank.dominio.investimentos.aplicacao.*;
import br.com.cesbank.cesbank.dominio.investimentos.produtoinvestimento.ProdutoInvestimentoIdentificador;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.ContaBancariaIdentificador;
import dev.sauloaraujo.d5.framework.dominio.spi.IAgregadoRepositorio;
import java.util.List;

public interface IAplicacaoRepositorio
    extends IAgregadoRepositorio<AplicacaoIdentificador, Aplicacao> {
  void bloquear(AplicacaoIdentificador identificador);

  boolean existePorProduto(ProdutoInvestimentoIdentificador produto);

  boolean existePosicaoAcao(ContaBancariaIdentificador conta, ProdutoInvestimentoIdentificador produto);

  AplicacaoIdentificador identificarPosicaoAcao(
      ContaBancariaIdentificador conta, ProdutoInvestimentoIdentificador produto);

  List<AplicacaoIdentificador> identificarRendaFixaAtivas();
}
