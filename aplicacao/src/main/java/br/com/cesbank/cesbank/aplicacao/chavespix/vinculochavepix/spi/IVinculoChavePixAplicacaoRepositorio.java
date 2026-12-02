package br.com.cesbank.cesbank.aplicacao.chavespix.vinculochavepix.spi;

import br.com.cesbank.cesbank.aplicacao.chavespix.vinculochavepix.*;
import dev.sauloaraujo.d5.framework.aplicacao.IOrdenacao;
import dev.sauloaraujo.d5.framework.aplicacao.spi.IAgregadoAplicacaoRepositorio;

public interface IVinculoChavePixAplicacaoRepositorio
    extends IAgregadoAplicacaoRepositorio<VinculoChavePixProjecao, VinculoChavePixConsulta> {
  enum Ordenacao implements IOrdenacao<VinculoChavePixProjecao> {
    CRIADO_EM
  }
}