package br.com.cesbank.cesbank.aplicacao.investimentos.aplicacao;

import java.util.*;

public record PainelMercado(
    List<Indicador> indicadores, List<Cotacao> cotacoes, String corretagem, String consultadoEm) {
  public record Indicador(String nome, String valor, String unidade, String data, String fonte) {
    public Indicador {
      Objects.requireNonNull(nome);
      Objects.requireNonNull(valor);
      Objects.requireNonNull(unidade);
      Objects.requireNonNull(data);
      Objects.requireNonNull(fonte);
    }
  }

  public record Cotacao(
      String codigo,
      String preco,
      String variacaoPercentual,
      String atualizadoEm,
      String fonte,
      boolean reserva) {
    public Cotacao {
      Objects.requireNonNull(codigo);
      Objects.requireNonNull(preco);
      Objects.requireNonNull(variacaoPercentual);
      Objects.requireNonNull(atualizadoEm);
      Objects.requireNonNull(fonte);
    }
  }

  public PainelMercado {
    indicadores = List.copyOf(indicadores);
    cotacoes = List.copyOf(cotacoes);
    Objects.requireNonNull(corretagem);
    Objects.requireNonNull(consultadoEm);
  }
}
