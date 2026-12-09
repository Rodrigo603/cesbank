package br.com.cesbank.cesbank.aplicacao.cadastro.solicitacaoaberturaconta.spi;

import br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta.*;
import java.time.Instant;
import java.util.List;

public interface IRevisaoCadastro {
  record Pendente(
      String identificador, String nome, String cpf, List<DocumentoCadastral> documentos) {}

  List<Pendente> pendentes();

  void registrar(
      SolicitacaoAberturaContaIdentificador id,
      boolean documentosCompativeis,
      List<String> restricoes,
      String justificativa,
      String analista,
      Instant instante);
}
