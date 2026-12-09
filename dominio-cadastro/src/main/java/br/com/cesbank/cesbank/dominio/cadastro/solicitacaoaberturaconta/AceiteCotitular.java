package br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta;

import java.time.Instant;
import java.util.Objects;
import org.apache.commons.lang3.Validate;

public record AceiteCotitular(
    String cpf,
    String cliente,
    String usuario,
    Instant instante,
    String versaoTermos,
    String versaoPrivacidade)
    implements dev.sauloaraujo.d5.framework.dominio.IObjetoValor {
  public AceiteCotitular {
    new br.com.cesbank.cesbank.dominio.cadastro.cliente.Cpf(cpf);
    Validate.notBlank(cliente, "Cliente obrigatório");
    Validate.notBlank(usuario, "Usuário obrigatório");
    Objects.requireNonNull(instante);
    Validate.notBlank(versaoTermos);
    Validate.notBlank(versaoPrivacidade);
  }
}
