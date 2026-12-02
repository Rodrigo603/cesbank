package br.com.cesbank.cesbank.dominio.operacoesbancarias.limitesconta;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.Dinheiro;
import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;
import java.util.Objects;
import org.apache.commons.lang3.Validate;

public record ValoresLimites(
    Dinheiro diario, Dinheiro porTransacao, Dinheiro noturno, Dinheiro saque)
    implements IObjetoValor {
  public ValoresLimites {
    Objects.requireNonNull(diario);
    Objects.requireNonNull(porTransacao);
    Objects.requireNonNull(noturno);
    Objects.requireNonNull(saque);
    Validate.isTrue(diario.moeda().equals(porTransacao.moeda()), "Moedas dos limites diferentes");
    Validate.isTrue(diario.moeda().equals(noturno.moeda()), "Moedas dos limites diferentes");
    Validate.isTrue(diario.moeda().equals(saque.moeda()), "Moedas dos limites diferentes");
    Validate.isTrue(!noturno.maiorQue(porTransacao),
        "O limite noturno não pode superar o limite por transação");
  }
}
