package br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria;

import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;
import java.math.*;
import java.time.LocalTime;
import java.util.*;
import org.apache.commons.lang3.Validate;

public record LimitesTransferencia(Dinheiro diario, Dinheiro porTransacao, Dinheiro noturno)
    implements IObjetoValor {
  public static final Dinheiro TETO_DIARIO = Dinheiro.reais("20000.00");
  public static final Dinheiro TETO_POR_TRANSACAO = Dinheiro.reais("10000.00");
  public static final Dinheiro TETO_NOTURNO = Dinheiro.reais("1000.00");
  public static final LocalTime INICIO_NOTURNO = LocalTime.of(20, 0);
  public static final LocalTime FIM_NOTURNO = LocalTime.of(6, 0);

  public LimitesTransferencia {
    Objects.requireNonNull(diario);
    Objects.requireNonNull(porTransacao);
    Objects.requireNonNull(noturno);
    Validate.isTrue(!diario.maiorQue(TETO_DIARIO), "O limite diário excede o teto do sistema");
    Validate.isTrue(
        !porTransacao.maiorQue(TETO_POR_TRANSACAO),
        "O limite por transação excede o teto do sistema");
    Validate.isTrue(!noturno.maiorQue(TETO_NOTURNO), "O limite noturno excede o teto do sistema");
    Validate.isTrue(
        !porTransacao.maiorQue(diario), "O limite por transação não pode superar o diário");
    Validate.isTrue(
        !noturno.maiorQue(porTransacao), "O limite noturno não pode superar o por transação");
  }

  public static LimitesTransferencia maximos() {
    return new LimitesTransferencia(TETO_DIARIO, TETO_POR_TRANSACAO, TETO_NOTURNO);
  }

  public static LimitesTransferencia limitadosAosTetos(
      BigDecimal diario, BigDecimal porTransacao, BigDecimal noturno) {
    var d = limitar(diario, TETO_DIARIO);
    var t = limitar(porTransacao, d.maiorQue(TETO_POR_TRANSACAO) ? TETO_POR_TRANSACAO : d);
    var n = limitar(noturno, t.maiorQue(TETO_NOTURNO) ? TETO_NOTURNO : t);
    return new LimitesTransferencia(d, t, n);
  }

  private static Dinheiro limitar(BigDecimal valor, Dinheiro teto) {
    Objects.requireNonNull(valor);
    Validate.isTrue(valor.signum() >= 0, "Limite negativo");
    var dinheiro =
        new Dinheiro(valor.setScale(Dinheiro.CASAS_DECIMAIS, RoundingMode.DOWN), Dinheiro.REAL);
    return dinheiro.maiorQue(teto) ? teto : dinheiro;
  }

  public static boolean isHorarioNoturno(LocalTime horario) {
    Objects.requireNonNull(horario);
    return !horario.isBefore(INICIO_NOTURNO) || horario.isBefore(FIM_NOTURNO);
  }

  public Optional<RecusaMovimentacao> avaliar(
      Dinheiro valor, Dinheiro transferidoNoDia, boolean noturno) {
    Objects.requireNonNull(valor);
    Objects.requireNonNull(transferidoNoDia);
    if (valor.maiorQue(porTransacao))
      return Optional.of(RecusaMovimentacao.LIMITE_POR_TRANSACAO_EXCEDIDO);
    if (noturno && valor.maiorQue(this.noturno))
      return Optional.of(RecusaMovimentacao.LIMITE_NOTURNO_EXCEDIDO);
    return avaliarDiario(valor, transferidoNoDia);
  }

  public Optional<RecusaMovimentacao> avaliarDiario(Dinheiro valor, Dinheiro debitadoNoDia) {
    Objects.requireNonNull(valor);
    Objects.requireNonNull(debitadoNoDia);
    if (debitadoNoDia.somar(valor).maiorQue(diario))
      return Optional.of(RecusaMovimentacao.LIMITE_DIARIO_EXCEDIDO);
    return Optional.empty();
  }
}
