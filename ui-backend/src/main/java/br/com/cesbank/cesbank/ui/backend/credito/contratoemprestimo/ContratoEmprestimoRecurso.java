package br.com.cesbank.cesbank.ui.backend.credito.contratoemprestimo;

import br.com.cesbank.cesbank.aplicacao.credito.contratoemprestimo.*;
import br.com.cesbank.cesbank.dominio.credito.contratoemprestimo.*;
import java.math.*;
import java.util.*;

public final class ContratoEmprestimoRecurso {
  private ContratoEmprestimoRecurso() {}

  public record Cancelamento(String motivo) {
    public Cancelamento {
      Objects.requireNonNull(motivo);
    }
  }

  public record Contratacao(String conta, BigDecimal valorAceito) {
    public Contratacao {
      Objects.requireNonNull(conta);
      Objects.requireNonNull(valorAceito);
    }
  }

  public record Quitacao(
      ModalidadeQuitacao modalidade,
      BigDecimal valor,
      String comando,
      Optional<BigDecimal> valorEsperado) {
    public Quitacao {
      Objects.requireNonNull(modalidade);
      Objects.requireNonNull(valor);
      Objects.requireNonNull(comando);
      Objects.requireNonNull(valorEsperado);
    }
  }

  public record Parcela(
      int numero,
      java.time.LocalDate vencimento,
      String valor,
      String juros,
      String amortizacao,
      String situacao) {
    public static Parcela de(ParcelaEmprestimo p) {
      return new Parcela(
          p.numero(),
          p.vencimento(),
          p.valor().toPlainString(),
          p.juros().toPlainString(),
          p.amortizacao().toPlainString(),
          p.situacao().name());
    }
  }

  public static Map<String, Object> de(ContratoEmprestimoProjecao c) {
    var resposta = new LinkedHashMap<String, Object>();
    resposta.put("identificador", c.identificador());
    resposta.put("situacao", c.situacao());
    c.conta().ifPresent(conta -> resposta.put("conta", conta));
    resposta.put("valor", c.valor());
    resposta.put("saldoPrincipal", c.saldoPrincipal());
    resposta.put("parcelas", c.parcelas().stream().map(Parcela::de).toList());
    resposta.put("historico", c.historico());
    return resposta;
  }

  public static Map<String, Object> de(QuitacaoAntecipada q) {
    return Map.of(
        "modalidade",
        q.modalidade(),
        "principal",
        q.principal().toPlainString(),
        "encargos",
        q.encargos().toPlainString(),
        "descontoJuros",
        q.descontoJuros().toPlainString(),
        "valorPagar",
        q.valorPagar().toPlainString(),
        "data",
        q.data());
  }
}
