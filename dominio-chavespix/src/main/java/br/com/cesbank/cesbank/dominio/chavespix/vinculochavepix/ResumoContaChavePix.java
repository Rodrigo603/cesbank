package br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix;

import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;
import org.apache.commons.lang3.Validate;

public record ResumoContaChavePix(TipoPessoa tipoPessoa, int limite, int ativas)
    implements IObjetoValor {
  public ResumoContaChavePix {
    java.util.Objects.requireNonNull(tipoPessoa);
    Validate.isTrue(limite > 0, "Limite de chaves deve ser positivo");
    Validate.isTrue(ativas >= 0 && ativas <= limite, "Quantidade ativa fora do limite");
  }
}