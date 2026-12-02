package br.com.cesbank.cesbank.dominio.investimentos.produtoinvestimento;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.Dinheiro;
import dev.sauloaraujo.d5.framework.dominio.IAgregado;
import java.time.LocalDate;
import java.util.*;
import org.apache.commons.lang3.Validate;

public final class ProdutoInvestimento implements IAgregado<ProdutoInvestimentoIdentificador> {
  public static final int TAMANHO_NOME = 100;
  public static final int TAMANHO_CODIGO = 6;
  public static final String FORMATO_CODIGO = "[A-Z]{4}[0-9]{1,2}";
  public static final String VALOR_ABAIXO_DO_MINIMO =
      "ValorAbaixoDoMinimo: O valor da aplicação é inferior ao mínimo definido para o produto.";
  public static final String PRODUTO_INDISPONIVEL =
      "ProdutoIndisponivel: O produto de investimento não está disponível para aplicação.";
  private final Optional<ProdutoInvestimentoIdentificador> identificador;
  private final String nome;
  private final TipoAtivo tipoAtivo;
  private final Optional<Rentabilidade> rentabilidade;
  private final Liquidez liquidez;
  private final int carenciaDias;
  private final Dinheiro aplicacaoMinima;
  private final Optional<String> codigoNegociacao;
  private final boolean disponivel;

  public ProdutoInvestimento(
      Optional<ProdutoInvestimentoIdentificador> identificador,
      String nome,
      TipoAtivo tipoAtivo,
      Optional<Rentabilidade> rentabilidade,
      Liquidez liquidez,
      int carenciaDias,
      Dinheiro aplicacaoMinima,
      Optional<String> codigoNegociacao,
      boolean disponivel) {
    this.identificador = Objects.requireNonNull(identificador);
    this.nome = Validate.notBlank(nome, "Nome do produto obrigatório").trim();
    this.tipoAtivo = Objects.requireNonNull(tipoAtivo);
    this.rentabilidade = Objects.requireNonNull(rentabilidade);
    this.liquidez = Objects.requireNonNull(liquidez);
    this.carenciaDias = carenciaDias;
    this.aplicacaoMinima = Objects.requireNonNull(aplicacaoMinima);
    this.codigoNegociacao =
        Objects.requireNonNull(codigoNegociacao).map(c -> c.trim().toUpperCase(Locale.ROOT));
    this.disponivel = disponivel;
    Validate.isTrue(this.nome.length() <= TAMANHO_NOME, "Nome do produto excede 100 caracteres");
    Validate.isTrue(aplicacaoMinima.isPositivo(), "A aplicação mínima deve ser positiva");
    if (tipoAtivo.isRendaFixa()) {
      Validate.isTrue(rentabilidade.isPresent(), "Renda fixa exige rentabilidade");
      Validate.isTrue(
          this.codigoNegociacao.isEmpty(), "Renda fixa não tem código de negociação");
      Validate.isTrue(
          tipoAtivo != TipoAtivo.FUNDO
              || rentabilidade.orElseThrow().tipo() == TipoRentabilidade.POS_FIXADO_CDI,
          "Fundo é sempre pós-fixado em percentual do CDI");
    } else {
      Validate.isTrue(rentabilidade.isEmpty(), "Ação não tem rentabilidade garantida");
      Validate.isTrue(
          this.codigoNegociacao.filter(c -> c.matches(FORMATO_CODIGO)).isPresent(),
          "Ação exige código de negociação no formato PETR4");
      Validate.isTrue(liquidez == Liquidez.DIARIA, "Ação tem liquidez diária");
    }
    if (liquidez == Liquidez.CARENCIA)
      Validate.isTrue(carenciaDias > 0, "Carência exige número de dias positivo");
    else Validate.isTrue(carenciaDias == 0, "Liquidez diária não tem carência");
  }

  public boolean isRendaFixa() {
    return tipoAtivo.isRendaFixa();
  }

  public void validarAplicacao(Dinheiro valor) {
    Objects.requireNonNull(valor);
    Validate.isTrue(!aplicacaoMinima.maiorQue(valor), VALOR_ABAIXO_DO_MINIMO);
    Validate.validState(disponivel, PRODUTO_INDISPONIVEL);
  }

  public Optional<LocalDate> carenciaAte(LocalDate dataAplicacao) {
    Objects.requireNonNull(dataAplicacao);
    return liquidez == Liquidez.CARENCIA
        ? Optional.of(dataAplicacao.plusDays(carenciaDias))
        : Optional.empty();
  }

  @Override
  public Optional<ProdutoInvestimentoIdentificador> getIdentificador() {
    return identificador;
  }

  public String getNome() {
    return nome;
  }

  public TipoAtivo getTipoAtivo() {
    return tipoAtivo;
  }

  public Optional<Rentabilidade> getRentabilidade() {
    return rentabilidade;
  }

  public Liquidez getLiquidez() {
    return liquidez;
  }

  public int getCarenciaDias() {
    return carenciaDias;
  }

  public Dinheiro getAplicacaoMinima() {
    return aplicacaoMinima;
  }

  public Optional<String> getCodigoNegociacao() {
    return codigoNegociacao;
  }

  public boolean isDisponivel() {
    return disponivel;
  }
}
