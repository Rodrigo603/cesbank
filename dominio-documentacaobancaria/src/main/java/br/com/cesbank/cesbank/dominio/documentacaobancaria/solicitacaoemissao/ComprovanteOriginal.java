package br.com.cesbank.cesbank.dominio.documentacaobancaria.solicitacaoemissao;

import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;
import java.util.Objects;

public record ComprovanteOriginal(ContaDocumento conta, LancamentoDocumento operacao)
    implements IObjetoValor {
  public ComprovanteOriginal {
    Objects.requireNonNull(conta);
    Objects.requireNonNull(operacao);
  }
}
