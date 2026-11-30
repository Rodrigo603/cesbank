package br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta;

import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;
import java.time.Instant;
import java.util.Objects;
import org.apache.commons.lang3.Validate;

public record AceiteTermos(
    String versaoTermos, String versaoPrivacidade, Instant instante, String origem)
    implements IObjetoValor {
  public AceiteTermos {
    versaoTermos = Validate.notBlank(versaoTermos, "Aceite dos termos obrigatório");
    versaoPrivacidade = Validate.notBlank(versaoPrivacidade, "Aceite da privacidade obrigatório");
    Objects.requireNonNull(instante);
    origem = Validate.notBlank(origem, "Origem obrigatória");
  }
}
