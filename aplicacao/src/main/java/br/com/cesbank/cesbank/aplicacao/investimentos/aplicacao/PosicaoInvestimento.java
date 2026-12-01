package br.com.cesbank.cesbank.aplicacao.investimentos.aplicacao;

import br.com.cesbank.cesbank.dominio.investimentos.produtoinvestimento.TipoAtivo;
import java.util.*;

public record PosicaoInvestimento(List<Item> itens, String totalAplicado, String totalAtual) {
  public record Item(
      String produto,
      String nome,
      TipoAtivo tipoAtivo,
      String valorAplicado,
      String resultado,
      String valorAtual) {
    public Item {
      Objects.requireNonNull(produto);
      Objects.requireNonNull(nome);
      Objects.requireNonNull(tipoAtivo);
      Objects.requireNonNull(valorAplicado);
      Objects.requireNonNull(resultado);
      Objects.requireNonNull(valorAtual);
    }
  }

  public PosicaoInvestimento {
    itens = List.copyOf(itens);
    Objects.requireNonNull(totalAplicado);
    Objects.requireNonNull(totalAtual);
  }
}
