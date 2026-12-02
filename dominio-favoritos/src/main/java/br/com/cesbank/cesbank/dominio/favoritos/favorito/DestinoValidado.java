package br.com.cesbank.cesbank.dominio.favoritos.favorito;

import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;
import java.util.*;
import org.apache.commons.lang3.Validate;

/**
 * Retrato imutável. A identidade canônica vem da conta resolvida, inclusive entre chaves distintas.
 */
public record DestinoValidado(
    DestinoFavorito destino, String identificadorDestino, Optional<String> nomeTitular)
    implements IObjetoValor {
  public DestinoValidado {
    Objects.requireNonNull(destino);
    Validate.notBlank(identificadorDestino, "Identidade do destino obrigatória");
    Validate.isTrue(
        identificadorDestino.length() <= 500, "Identidade do destino excede 500 caracteres");
    Objects.requireNonNull(nomeTitular)
        .ifPresent(n -> Validate.notBlank(n, "Nome do titular vazio"));
    Validate.isTrue(
        destino.tipo() != TipoDestinoFavorito.PIX || nomeTitular.isPresent(),
        "Pix exige nome do titular resolvido");
  }
}
