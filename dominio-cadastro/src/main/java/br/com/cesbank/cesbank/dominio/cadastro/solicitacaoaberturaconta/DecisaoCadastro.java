package br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta;

import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;
import java.time.Instant;
import java.util.Objects;
import org.apache.commons.lang3.Validate;

public record DecisaoCadastro(boolean aprovada, String motivo, String criterio, Instant instante)
    implements IObjetoValor {
  public DecisaoCadastro {
    motivo = Validate.notBlank(motivo, "Motivo obrigatório");
    criterio = Validate.notBlank(criterio, "Critério obrigatório");
    Objects.requireNonNull(instante);
  }
}
