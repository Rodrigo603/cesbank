package br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta.spi;

import br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta.*;
import dev.sauloaraujo.d5.framework.dominio.spi.IAgregadoRepositorio;

public interface ISolicitacaoAberturaContaRepositorio
    extends IAgregadoRepositorio<SolicitacaoAberturaContaIdentificador, SolicitacaoAberturaConta> {
  boolean existePorRequisicao(String requisicao);

  SolicitacaoAberturaConta buscarPorRequisicao(String requisicao);
}
