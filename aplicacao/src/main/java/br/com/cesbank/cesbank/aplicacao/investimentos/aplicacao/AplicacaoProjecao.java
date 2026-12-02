package br.com.cesbank.cesbank.aplicacao.investimentos.aplicacao;

import br.com.cesbank.cesbank.dominio.investimentos.aplicacao.*;
import br.com.cesbank.cesbank.dominio.investimentos.produtoinvestimento.TipoAtivo;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.Dinheiro;
import dev.sauloaraujo.d5.framework.aplicacao.IProjecao;
import java.math.*;
import java.time.LocalDate;
import java.util.*;
import org.jspecify.annotations.Nullable;

public record AplicacaoProjecao(
    String identificador,
    String produto,
    String nomeProduto,
    TipoAtivo tipoAtivo,
    LocalDate dataAplicacao,
    SituacaoAplicacao situacao,
    String valorAplicado,
    String saldo,
    long quantidade,
    Optional<String> codigoNegociacao)
    implements IProjecao<Aplicacao> {
  public AplicacaoProjecao {
    Objects.requireNonNull(identificador);
    Objects.requireNonNull(produto);
    Objects.requireNonNull(nomeProduto);
    Objects.requireNonNull(tipoAtivo);
    Objects.requireNonNull(dataAplicacao);
    Objects.requireNonNull(situacao);
    Objects.requireNonNull(valorAplicado);
    Objects.requireNonNull(saldo);
    Objects.requireNonNull(codigoNegociacao);
  }

  public AplicacaoProjecao(
      Long identificador,
      Long produto,
      String nomeProduto,
      TipoAtivo tipoAtivo,
      LocalDate dataAplicacao,
      SituacaoAplicacao situacao,
      BigDecimal principal,
      BigDecimal fator,
      String moeda,
      long quantidade,
      BigDecimal precoMedio,
      @Nullable String codigoNegociacao) {
    this(
        Objects.requireNonNull(identificador).toString(),
        Objects.requireNonNull(produto).toString(),
        nomeProduto,
        tipoAtivo,
        dataAplicacao,
        situacao,
        aplicado(tipoAtivo, principal, quantidade, precoMedio, moeda),
        tipoAtivo.isRendaFixa()
            ? new Dinheiro(principal.multiply(fator).setScale(2, RoundingMode.HALF_EVEN), moeda)
                .formatado()
            : aplicado(tipoAtivo, principal, quantidade, precoMedio, moeda),
        quantidade,
        Optional.ofNullable(codigoNegociacao));
  }

  private static String aplicado(
      TipoAtivo tipo, BigDecimal principal, long quantidade, BigDecimal precoMedio, String moeda) {
    return new Dinheiro(
            tipo.isRendaFixa() ? principal : precoMedio.multiply(BigDecimal.valueOf(quantidade)),
            moeda)
        .formatado();
  }
}
