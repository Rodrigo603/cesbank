package br.com.cesbank.cesbank.dominio.operacoesbancarias.limitesconta.spi;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.limitesconta.ConfirmacaoSegundoFator;
import java.time.LocalDateTime;

public interface ISegundoFatorLimites {
  ConfirmacaoSegundoFator verificar(String cliente, String codigo, LocalDateTime instante);
}
