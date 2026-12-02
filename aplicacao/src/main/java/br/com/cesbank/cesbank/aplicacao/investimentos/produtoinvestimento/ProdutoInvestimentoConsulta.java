package br.com.cesbank.cesbank.aplicacao.investimentos.produtoinvestimento;

import br.com.cesbank.cesbank.aplicacao.investimentos.produtoinvestimento.spi.IProdutoInvestimentoAplicacaoRepositorio.Ordenacao;
import dev.sauloaraujo.d5.framework.aplicacao.impl.Consulta;
import java.util.*;

public final class ProdutoInvestimentoConsulta extends Consulta<Ordenacao> {
  private final Optional<Boolean> disponivel;

  public ProdutoInvestimentoConsulta(
      Optional<Ordenacao> ordenacao,
      Optional<Boolean> descendente,
      Optional<Integer> indicePagina,
      Optional<Integer> tamanhoPagina,
      Optional<Boolean> disponivel) {
    super(
        ordenacao.or(() -> Optional.of(Ordenacao.NOME)),
        descendente.or(() -> Optional.of(false)),
        indicePagina,
        tamanhoPagina.or(() -> Optional.of(20)));
    this.disponivel = Objects.requireNonNull(disponivel);
  }

  public Optional<Boolean> getDisponivel() {
    return disponivel;
  }
}
