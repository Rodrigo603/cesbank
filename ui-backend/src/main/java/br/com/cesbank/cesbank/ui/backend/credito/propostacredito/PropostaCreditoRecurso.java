package br.com.cesbank.cesbank.ui.backend.credito.propostacredito;

import br.com.cesbank.cesbank.aplicacao.credito.propostacredito.*;
import br.com.cesbank.cesbank.dominio.credito.contratoemprestimo.*;
import java.math.*;
import java.time.*;
import java.util.*;

public final class PropostaCreditoRecurso {
  private PropostaCreditoRecurso() {}

  public static Map<String, Object> de(
      PropostaCreditoProjecao proposta, Optional<ContratoEmprestimo> contrato) {
    var recurso = new LinkedHashMap<String, Object>(de(proposta));
    Objects.requireNonNull(contrato)
        .ifPresent(
            c -> {
              recurso.put("contratoAssociado", c.getIdentificador().orElseThrow().toString());
              recurso.put("situacaoContrato", c.getSituacao().name());
            });
    return recurso;
  }

  public static Map<String, Object> politica(
      br.com.cesbank.cesbank.dominio.credito.propostacredito.PoliticaCredito p) {
    return Map.ofEntries(
        Map.entry("valorMinimo", p.valorMinimo().toPlainString()),
        Map.entry("valorMaximo", p.valorMaximo().toPlainString()),
        Map.entry("mesesMinimos", p.mesesMinimos()),
        Map.entry("mesesMaximos", p.mesesMaximos()),
        Map.entry("jurosMensais", p.jurosMensais().toPlainString()),
        Map.entry("comprometimentoMaximo", p.comprometimentoMaximo().toPlainString()),
        Map.entry("validadeMinutos", p.validadeMinutos()),
        Map.entry("carenciaDias", p.carenciaDias()),
        Map.entry("tarifa", p.tarifa().toPlainString()),
        Map.entry("aliquotaFixa", p.aliquotaFixa().toPlainString()),
        Map.entry("aliquotaDiaria", p.aliquotaDiaria().toPlainString()),
        Map.entry("tetoDiasTributo", p.tetoDiasTributo()),
        Map.entry("multa", p.multa().toPlainString()),
        Map.entry("moraMensal", p.moraMensal().toPlainString()));
  }

  public record Simulacao(BigDecimal valor, int meses, LocalDate primeiroVencimento) {
    public Simulacao {
      Objects.requireNonNull(valor);
      Objects.requireNonNull(primeiroVencimento);
    }
  }

  public record Parcela(
      int numero,
      LocalDate vencimento,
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

  public static Map<String, Object> de(PropostaCreditoProjecao p) {
    var m = new LinkedHashMap<String, Object>();
    m.put("identificador", p.identificador());
    m.put("situacao", p.situacao());
    m.put("valor", p.valor());
    m.put("meses", p.meses());
    m.put("jurosMensais", p.jurosMensais());
    m.put("parcela", p.parcela());
    m.put("total", p.total());
    m.put("tarifa", p.tarifa());
    m.put("tributo", p.tributo());
    m.put("liquido", p.liquido());
    m.put("cetMensal", p.cetMensal());
    m.put("cetAnual", p.cetAnual());
    m.put("expiraEm", p.expiraEm());
    p.decisao().ifPresent(d -> m.put("decisao", d));
    m.put("parcelas", p.parcelas().stream().map(Parcela::de).toList());
    return m;
  }
}
