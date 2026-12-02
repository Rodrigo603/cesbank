package br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.spi;

import java.util.NoSuchElementException;

public final class ChavePixNaoEncontradaExcecao extends NoSuchElementException {
  public ChavePixNaoEncontradaExcecao() {
    super("ChaveNaoEncontrada: Não há vínculo ativo para a chave informada.");
  }
}
