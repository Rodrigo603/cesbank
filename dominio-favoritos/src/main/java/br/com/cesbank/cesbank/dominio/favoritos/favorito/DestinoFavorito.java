package br.com.cesbank.cesbank.dominio.favoritos.favorito;

import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;
import java.util.*;
import org.apache.commons.lang3.Validate;

/** Entrada para resolução pelo módulo responsável por Pix/contas. Não replica essas entidades. */
public record DestinoFavorito(
    TipoDestinoFavorito tipo,
    Optional<String> tipoChave,
    Optional<String> chave,
    Optional<String> instituicao,
    Optional<String> agencia,
    Optional<String> conta,
    Optional<String> documento)
    implements IObjetoValor {
  public DestinoFavorito {
    Objects.requireNonNull(tipo);
    tipoChave = limpar(tipoChave);
    chave = limpar(chave);
    instituicao = limpar(instituicao);
    agencia = limpar(agencia);
    conta = limpar(conta);
    documento = limpar(documento);
    if (tipo == TipoDestinoFavorito.PIX) {
      Validate.isTrue(
          tipoChave.isPresent() && chave.isPresent(), "Informe tipo e valor da chave Pix");
      Validate.isTrue(
          Set.of("CPF", "CNPJ", "EMAIL", "TELEFONE", "ALEATORIA").contains(tipoChave.orElseThrow()),
          "Tipo de chave inválido");
      Validate.isTrue(
          instituicao.isEmpty() && agencia.isEmpty() && conta.isEmpty() && documento.isEmpty(),
          "Informe somente uma forma de destino");
    } else {
      Validate.isTrue(
          instituicao.isPresent()
              && agencia.isPresent()
              && conta.isPresent()
              && documento.isPresent(),
          "Informe instituição, agência, conta e documento");
      Validate.isTrue(
          tipoChave.isEmpty() && chave.isEmpty(), "Informe somente uma forma de destino");
    }
  }

  private static Optional<String> limpar(Optional<String> valor) {
    Objects.requireNonNull(valor);
    return valor.map(
        v -> {
          var texto = Validate.notBlank(v, "Campo de destino vazio").trim();
          Validate.isTrue(texto.length() <= 500, "Campo de destino excede 500 caracteres");
          return texto;
        });
  }

  public static DestinoFavorito pix(String tipo, String chave) {
    return new DestinoFavorito(
        TipoDestinoFavorito.PIX,
        Optional.of(tipo),
        Optional.of(chave),
        Optional.empty(),
        Optional.empty(),
        Optional.empty(),
        Optional.empty());
  }
}
