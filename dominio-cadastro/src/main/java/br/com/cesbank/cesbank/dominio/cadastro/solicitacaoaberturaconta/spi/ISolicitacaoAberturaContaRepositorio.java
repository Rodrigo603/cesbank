package br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta.spi;

import br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta.*;
import dev.sauloaraujo.d5.framework.dominio.spi.IAgregadoRepositorio;

public interface ISolicitacaoAberturaContaRepositorio
    extends IAgregadoRepositorio<SolicitacaoAberturaContaIdentificador, SolicitacaoAberturaConta> {
  default void bloquear(SolicitacaoAberturaContaIdentificador id) {
    throw new IllegalStateException("Bloqueio de solicitação indisponível");
  }

  default java.util.List<SolicitacaoAberturaConta> doTitular(String cpf) {
    return java.util.List.of();
  }

  boolean existePorRequisicao(String requisicao);

  SolicitacaoAberturaConta buscarPorRequisicao(String requisicao);
}
