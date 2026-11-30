package br.com.cesbank.cesbank.dominio.cadastro.cliente;

import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;
import java.util.*;
import org.apache.commons.lang3.Validate;

public record Endereco(
    String logradouro, String bairro, String municipio, String uf, String cep, String codigoIbge)
    implements IObjetoValor {
  public Endereco {
    logradouro = Validate.notBlank(logradouro, "Logradouro obrigatório");
    bairro = Validate.notBlank(bairro, "Bairro obrigatório");
    municipio = Validate.notBlank(municipio, "Município obrigatório");
    Objects.requireNonNull(uf);
    Validate.isTrue(
        Set.of(
                "AC", "AL", "AP", "AM", "BA", "CE", "DF", "ES", "GO", "MA", "MT", "MS", "MG", "PA",
                "PB", "PR", "PE", "PI", "RJ", "RN", "RS", "RO", "RR", "SC", "SP", "SE", "TO")
            .contains(uf),
        "UF inválida");
    Validate.matchesPattern(Objects.requireNonNull(cep), "[0-9]{8}", "CEP inválido");
    Validate.matchesPattern(Objects.requireNonNull(codigoIbge), "[0-9]{7}", "Código IBGE inválido");
  }
}
