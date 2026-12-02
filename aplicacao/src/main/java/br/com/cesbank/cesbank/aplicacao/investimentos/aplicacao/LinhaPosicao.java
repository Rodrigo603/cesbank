package br.com.cesbank.cesbank.aplicacao.investimentos.aplicacao;

import br.com.cesbank.cesbank.dominio.investimentos.produtoinvestimento.TipoAtivo;
import java.math.BigDecimal;
import java.util.*;
import org.jspecify.annotations.Nullable;

public record LinhaPosicao(
    String produto,
    String nome,
    TipoAtivo tipoAtivo,
    Optional<String> codigoNegociacao,
    BigDecimal principal,
    BigDecimal saldoRendaFixa,
    long quantidade,
    BigDecimal custoAcoes) {
  public LinhaPosicao {
    Objects.requireNonNull(produto);
    Objects.requireNonNull(nome);
    Objects.requireNonNull(tipoAtivo);
    Objects.requireNonNull(codigoNegociacao);
    Objects.requireNonNull(principal);
    Objects.requireNonNull(saldoRendaFixa);
    Objects.requireNonNull(custoAcoes);
  }

  public LinhaPosicao(
      Long produto,
      String nome,
      TipoAtivo tipoAtivo,
      @Nullable String codigoNegociacao,
      @Nullable BigDecimal principal,
      @Nullable BigDecimal saldoRendaFixa,
      @Nullable Long quantidade,
      @Nullable BigDecimal custoAcoes) {
    this(
        Objects.requireNonNull(produto).toString(),
        nome,
        tipoAtivo,
        Optional.ofNullable(codigoNegociacao),
        Objects.requireNonNullElse(principal, BigDecimal.ZERO),
        Objects.requireNonNullElse(saldoRendaFixa, BigDecimal.ZERO),
        Objects.requireNonNullElse(quantidade, 0L),
        Objects.requireNonNullElse(custoAcoes, BigDecimal.ZERO));
  }
}
