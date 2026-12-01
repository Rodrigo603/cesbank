package br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia;

import dev.sauloaraujo.d5.framework.dominio.IIdentificador;
import dev.sauloaraujo.d5.framework.dominio.impl.ObjetoValorRegexAbstrato;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.Objects;
import java.util.random.RandomGenerator;
import org.apache.commons.lang3.Validate;

public final class IdentificadorPontaAPonta extends ObjetoValorRegexAbstrato
    implements IIdentificador {
  public static final int TAMANHO = 32;
  public static final String FORMATO = "[ED][0-9]{8}[0-9]{12}[A-Za-z0-9]{11}";
  public static final char LETRA_TRANSFERENCIA = 'E';
  private static final int TAMANHO_SUFIXO = 11;
  private static final String ALFABETO =
      "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
  private static final DateTimeFormatter DATA_HORA =
      DateTimeFormatter.ofPattern("yyyyMMddHHmm").withZone(ZoneOffset.UTC);

  public IdentificadorPontaAPonta(String valor) {
    super(valor, FORMATO, "Identificador de ponta a ponta inválido: %s");
  }

  public static IdentificadorPontaAPonta gerar(
      String instituicao, Instant instante, RandomGenerator aleatorio) {
    Validate.matchesPattern(instituicao, "[0-9]{8}", "Código de instituição inválido");
    Objects.requireNonNull(instante);
    Objects.requireNonNull(aleatorio);
    var texto = new StringBuilder(TAMANHO);
    texto.append(LETRA_TRANSFERENCIA).append(instituicao).append(DATA_HORA.format(instante));
    for (int i = 0; i < TAMANHO_SUFIXO; i++)
      texto.append(ALFABETO.charAt(aleatorio.nextInt(ALFABETO.length())));
    return new IdentificadorPontaAPonta(texto.toString());
  }
}
