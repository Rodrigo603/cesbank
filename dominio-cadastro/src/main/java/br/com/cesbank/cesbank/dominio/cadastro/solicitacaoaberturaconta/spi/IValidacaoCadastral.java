package br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta.spi;

import br.com.cesbank.cesbank.dominio.cadastro.cliente.Cpf;
import br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta.DocumentoCadastral;
import java.util.List;

/** Evidência consultada no servidor; nunca aceitar o resultado informado pelo navegador. */
public interface IValidacaoCadastral {
  /** Provedores síncronos existentes continuam compatíveis. */
  default boolean aguardaAnalise(Cpf cpf, List<DocumentoCadastral> documentos) {
    return false;
  }

  boolean documentoCompativel(DocumentoCadastral documento, Cpf cpf);

  List<String> restricoes(Cpf cpf);
}
