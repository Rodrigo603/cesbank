package br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria;

import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;
import java.util.Objects;
import org.apache.commons.lang3.Validate;

public record DadosBancarios(String instituicao, String agencia, String numero)
    implements IObjetoValor {
  public static final String INSTITUICAO_CESBANK = "12345678";
  public static final int TAMANHO_INSTITUICAO = 8;
  public static final int TAMANHO_AGENCIA = 4;
  public static final int TAMANHO_NUMERO = 20;
  private static final int DIGITOS_VISIVEIS = 4;

  public DadosBancarios {
    Objects.requireNonNull(instituicao);
    Objects.requireNonNull(agencia);
    Objects.requireNonNull(numero);
    instituicao = instituicao.trim();
    agencia = agencia.trim();
    numero = numero.trim();
    Validate.matchesPattern(
        instituicao, "[0-9]{8}", "Código de instituição inválido: %s", instituicao);
    Validate.matchesPattern(agencia, "[0-9]{1,4}", "Agência inválida: %s", agencia);
    Validate.matchesPattern(numero, "[0-9]{1,20}", "Número da conta inválido: %s", numero);
  }

  public static DadosBancarios cesbank(String agencia, String numero) {
    return new DadosBancarios(INSTITUICAO_CESBANK, agencia, numero);
  }

  public boolean isCesbank() {
    return INSTITUICAO_CESBANK.equals(instituicao);
  }

  public String numeroMascarado() {
    int visiveis = Math.min(DIGITOS_VISIVEIS, numero.length());
    return "****" + numero.substring(numero.length() - visiveis);
  }
}
