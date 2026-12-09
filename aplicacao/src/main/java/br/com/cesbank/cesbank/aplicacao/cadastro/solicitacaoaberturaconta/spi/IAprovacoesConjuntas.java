package br.com.cesbank.cesbank.aplicacao.cadastro.solicitacaoaberturaconta.spi;

import java.time.Instant;
import java.util.*;

public interface IAprovacoesConjuntas {
  record Pendente(
      String identificador,
      String conta,
      String descricaoConta,
      String referencia,
      String valor,
      String moeda,
      String caminho,
      Set<String> titulares,
      Map<String, String> aprovacoes,
      boolean consumida) {}

  List<Pendente> listar(String cliente);

  void aprovar(String identificador, String cliente, String usuario, Instant instante);
}
