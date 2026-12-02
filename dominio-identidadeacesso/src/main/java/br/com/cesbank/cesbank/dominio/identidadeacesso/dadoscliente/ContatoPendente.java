package br.com.cesbank.cesbank.dominio.identidadeacesso.dadoscliente;

import java.time.Instant;
import java.util.Objects;
import org.apache.commons.lang3.Validate;

public record ContatoPendente(String tipo, String valor, String codigoResumo, Instant expiraEm) {
  public ContatoPendente {
    tipo = Validate.notBlank(tipo, "Tipo de contato obrigatório");
    valor = Validate.notBlank(valor, "Valor de contato obrigatório");
    Objects.requireNonNull(codigoResumo);
    Objects.requireNonNull(expiraEm);
  }
}
