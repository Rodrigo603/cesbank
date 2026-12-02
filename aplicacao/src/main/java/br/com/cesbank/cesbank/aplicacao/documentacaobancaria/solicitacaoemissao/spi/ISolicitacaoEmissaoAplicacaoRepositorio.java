package br.com.cesbank.cesbank.aplicacao.documentacaobancaria.solicitacaoemissao.spi;

import br.com.cesbank.cesbank.aplicacao.documentacaobancaria.solicitacaoemissao.*;
import dev.sauloaraujo.d5.framework.aplicacao.IOrdenacao;
import dev.sauloaraujo.d5.framework.aplicacao.spi.IAgregadoAplicacaoRepositorio;

public interface ISolicitacaoEmissaoAplicacaoRepositorio
    extends IAgregadoAplicacaoRepositorio<SolicitacaoEmissaoProjecao, SolicitacaoEmissaoConsulta> {
  enum Ordenacao implements IOrdenacao<SolicitacaoEmissaoProjecao> {
    IDENTIFICADOR
  }
}
