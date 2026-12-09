package br.com.cesbank.cesbank.dominio.operacoesbancarias.limitesconta.spi;

import java.time.LocalDateTime;

public interface IEmissaoSegundoFatorLimites {
  void emitir(String cliente, LocalDateTime instante);
}
