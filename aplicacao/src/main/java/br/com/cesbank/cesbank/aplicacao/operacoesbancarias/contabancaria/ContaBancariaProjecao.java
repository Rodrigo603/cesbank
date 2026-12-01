package br.com.cesbank.cesbank.aplicacao.operacoesbancarias.contabancaria;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.*;
import dev.sauloaraujo.d5.framework.aplicacao.IProjecao;
import java.math.BigDecimal;
import java.util.Objects;

public record ContaBancariaProjecao(
    String identificador,
    String instituicao,
    String agencia,
    String numero,
    TipoConta tipoConta,
    boolean ativa,
    String moeda,
    String saldo,
    String bloqueado,
    String saldoDisponivel,
    String limiteDiario,
    String limitePorTransacao,
    String limiteNoturno)
    implements IProjecao<ContaBancaria> {
  public ContaBancariaProjecao {
    Objects.requireNonNull(identificador);
    Objects.requireNonNull(instituicao);
    Objects.requireNonNull(agencia);
    Objects.requireNonNull(numero);
    Objects.requireNonNull(tipoConta);
    Objects.requireNonNull(moeda);
    Objects.requireNonNull(saldo);
    Objects.requireNonNull(bloqueado);
    Objects.requireNonNull(saldoDisponivel);
    Objects.requireNonNull(limiteDiario);
    Objects.requireNonNull(limitePorTransacao);
    Objects.requireNonNull(limiteNoturno);
  }

  public ContaBancariaProjecao(
      Long identificador,
      String instituicao,
      String agencia,
      String numero,
      TipoConta tipoConta,
      boolean ativa,
      String moeda,
      BigDecimal saldo,
      BigDecimal bloqueado,
      BigDecimal limiteDiario,
      BigDecimal limitePorTransacao,
      BigDecimal limiteNoturno) {
    this(
        Objects.requireNonNull(identificador).toString(),
        instituicao,
        agencia,
        numero,
        tipoConta,
        ativa,
        moeda,
        new Dinheiro(saldo, moeda).formatado(),
        new Dinheiro(bloqueado, moeda).formatado(),
        disponivel(new Dinheiro(saldo, moeda), new Dinheiro(bloqueado, moeda)),
        new Dinheiro(limiteDiario, moeda).formatado(),
        new Dinheiro(limitePorTransacao, moeda).formatado(),
        new Dinheiro(limiteNoturno, moeda).formatado());
  }

  private static String disponivel(Dinheiro saldo, Dinheiro bloqueado) {
    return bloqueado.maiorQue(saldo)
        ? Dinheiro.zero(saldo.moeda()).formatado()
        : saldo.subtrair(bloqueado).formatado();
  }
}
