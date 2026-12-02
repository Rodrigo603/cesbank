package br.com.cesbank.cesbank.aplicacao.investimentos.aplicacao.spi;

import br.com.cesbank.cesbank.aplicacao.investimentos.aplicacao.*;
import dev.sauloaraujo.d5.framework.aplicacao.IOrdenacao;
import dev.sauloaraujo.d5.framework.aplicacao.spi.IAgregadoAplicacaoRepositorio;
import java.util.List;

public interface IAplicacaoAplicacaoRepositorio
    extends IAgregadoAplicacaoRepositorio<AplicacaoProjecao, AplicacaoConsulta> {
  enum Ordenacao implements IOrdenacao<AplicacaoProjecao> {
    DATA_APLICACAO
  }

  List<LinhaPosicao> consolidarPorProduto(String cliente);
}
