package br.com.cesbank.cesbank.dominio.documentacaobancaria.solicitacaoemissao;

import br.com.cesbank.cesbank.dominio.documentacaobancaria.arquivogerado.FormatoArquivo;
import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;
import java.util.Objects;
import org.apache.commons.lang3.Validate;

public record PedidoSegundaVia(String conta, String transacao, FormatoArquivo formato)
    implements IObjetoValor {
  public PedidoSegundaVia {
    Validate.notBlank(conta, "Conta obrigatória");
    Validate.notBlank(transacao, "Transação obrigatória");
    Objects.requireNonNull(formato);
  }
}
