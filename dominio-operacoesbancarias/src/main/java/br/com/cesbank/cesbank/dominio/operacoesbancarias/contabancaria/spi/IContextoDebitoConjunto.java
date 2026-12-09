package br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.spi;

import java.util.*;

/** Vincula uma aprovação à requisição exata, sem acoplar o domínio ao HTTP. */
public interface IContextoDebitoConjunto {
  record Contexto(String identificador, String assinatura, String solicitante, String caminho) {}

  Optional<Contexto> atual();
}
