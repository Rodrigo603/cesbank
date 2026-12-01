package br.com.cesbank.cesbank.aplicacao.investimentos.produtoinvestimento;

import br.com.cesbank.cesbank.dominio.investimentos.produtoinvestimento.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.Dinheiro;
import dev.sauloaraujo.d5.framework.aplicacao.IProjecao;
import java.math.BigDecimal;
import java.util.*;
import org.jspecify.annotations.Nullable;

public record ProdutoInvestimentoProjecao(
    String identificador,
    String nome,
    TipoAtivo tipoAtivo,
    Optional<TipoRentabilidade> tipoRentabilidade,
    Optional<String> taxa,
    Liquidez liquidez,
    int carenciaDias,
    String aplicacaoMinima,
    Optional<String> codigoNegociacao,
    boolean disponivel)
    implements IProjecao<ProdutoInvestimento> {
  public ProdutoInvestimentoProjecao {
    Objects.requireNonNull(identificador);
    Objects.requireNonNull(nome);
    Objects.requireNonNull(tipoAtivo);
    Objects.requireNonNull(tipoRentabilidade);
    Objects.requireNonNull(taxa);
    Objects.requireNonNull(liquidez);
    Objects.requireNonNull(aplicacaoMinima);
    Objects.requireNonNull(codigoNegociacao);
  }

  public ProdutoInvestimentoProjecao(
      Long identificador,
      String nome,
      TipoAtivo tipoAtivo,
      @Nullable TipoRentabilidade tipoRentabilidade,
      @Nullable BigDecimal taxa,
      Liquidez liquidez,
      int carenciaDias,
      BigDecimal aplicacaoMinima,
      String moeda,
      @Nullable String codigoNegociacao,
      boolean disponivel) {
    this(
        Objects.requireNonNull(identificador).toString(),
        nome,
        tipoAtivo,
        Optional.ofNullable(tipoRentabilidade),
        Optional.ofNullable(taxa).map(BigDecimal::toPlainString),
        liquidez,
        carenciaDias,
        new Dinheiro(aplicacaoMinima, moeda).formatado(),
        Optional.ofNullable(codigoNegociacao),
        disponivel);
  }
}
