package br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix;

import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;
import org.apache.commons.lang3.Validate;

public record ChavePix(TipoChavePix tipo, String valor) implements IObjetoValor {
  private static final Pattern EMAIL =
      Pattern.compile(
          "(?=.{1,77}$)[a-z0-9.!#$%&'*+/=?^_`{|}~-]+@[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?(?:\\.[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?)*");
  private static final Pattern TELEFONE = Pattern.compile("\\+[1-9][0-9]{0,14}");

  public ChavePix {
    Objects.requireNonNull(tipo, "Tipo da chave obrigatório");
    valor = normalizar(tipo, valor);
    Validate.isTrue(formatoValido(tipo, valor), "Formato de chave Pix inválido");
  }

  public static ChavePix aleatoria() {
    return new ChavePix(TipoChavePix.ALEATORIA, UUID.randomUUID().toString());
  }

  private static String normalizar(TipoChavePix tipo, String valor) {
    var informado = Validate.notBlank(valor, "Valor da chave obrigatório");
    return tipo == TipoChavePix.EMAIL ? informado.toLowerCase(Locale.ROOT) : informado;
  }

  private static boolean formatoValido(TipoChavePix tipo, String valor) {
    return switch (tipo) {
      case CPF -> cpfValido(valor);
      case CNPJ -> cnpjValido(valor);
      case EMAIL -> EMAIL.matcher(valor).matches();
      case TELEFONE -> TELEFONE.matcher(valor).matches();
      case ALEATORIA -> uuidV4Valido(valor);
    };
  }

  private static boolean cpfValido(String valor) {
    if (!valor.matches("[0-9]{11}") || valor.chars().distinct().count() == 1) return false;
    int primeiro = digitoCpf(valor, 9, 10);
    int segundo = digitoCpf(valor, 10, 11);
    return valor.charAt(9) - '0' == primeiro && valor.charAt(10) - '0' == segundo;
  }

  private static int digitoCpf(String valor, int quantidade, int pesoInicial) {
    int soma = 0;
    for (int indice = 0; indice < quantidade; indice++)
      soma += (valor.charAt(indice) - '0') * (pesoInicial - indice);
    int resto = soma % 11;
    return resto < 2 ? 0 : 11 - resto;
  }

  private static boolean cnpjValido(String valor) {
    if (!valor.matches("[A-Z0-9]{12}[0-9]{2}") || valor.chars().distinct().count() == 1)
      return false;
    int primeiro = digitoCnpj(valor, 12, 2);
    if (valor.charAt(12) - '0' != primeiro) return false;
    int segundo = digitoCnpj(valor, 13, 2);
    return valor.charAt(13) - '0' == segundo;
  }

  private static int digitoCnpj(String valor, int quantidade, int pesoInicial) {
    int soma = 0;
    int peso = pesoInicial;
    for (int indice = quantidade - 1; indice >= 0; indice--) {
      soma += (valor.charAt(indice) - '0') * peso;
      peso = peso == 9 ? 2 : peso + 1;
    }
    int resto = soma % 11;
    return resto < 2 ? 0 : 11 - resto;
  }

  private static boolean uuidV4Valido(String valor) {
    try {
      var identificador = UUID.fromString(valor);
      return identificador.version() == 4 && identificador.toString().equals(valor.toLowerCase(Locale.ROOT));
    } catch (IllegalArgumentException erro) {
      return false;
    }
  }

  public boolean titularidadeCompativel(TipoPessoa tipoPessoa, String documento) {
    Objects.requireNonNull(tipoPessoa);
    Objects.requireNonNull(documento);
    return switch (tipo) {
      case CPF -> tipoPessoa == TipoPessoa.PF && valor.equals(documento);
      case CNPJ -> tipoPessoa == TipoPessoa.PJ && valor.equals(documento);
      case EMAIL, TELEFONE, ALEATORIA -> true;
    };
  }

  public boolean exigeConfirmacaoPosse() {
    return tipo == TipoChavePix.EMAIL || tipo == TipoChavePix.TELEFONE;
  }

  public String identidadeCanonica() {
    return tipo.name() + ":" + valor;
  }

  public static int valorAlfanumerico(char caractere) {
    Validate.isTrue(
        caractere >= '0' && caractere <= '9' || caractere >= 'A' && caractere <= 'Z',
        "Caractere inválido no CNPJ alfanumérico");
    return caractere - '0';
  }
}