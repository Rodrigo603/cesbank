package br.com.cesbank.cesbank.aplicacao.operacoesbancarias.transferencia.spi;

import br.com.cesbank.cesbank.aplicacao.operacoesbancarias.transferencia.*;
import dev.sauloaraujo.d5.framework.aplicacao.IOrdenacao;
import dev.sauloaraujo.d5.framework.aplicacao.spi.IAgregadoAplicacaoRepositorio;

public interface ITransferenciaAplicacaoRepositorio
    extends IAgregadoAplicacaoRepositorio<TransferenciaProjecao, TransferenciaConsulta> {
  enum Ordenacao implements IOrdenacao<TransferenciaProjecao> {
    CRIADA_EM
  }
}
