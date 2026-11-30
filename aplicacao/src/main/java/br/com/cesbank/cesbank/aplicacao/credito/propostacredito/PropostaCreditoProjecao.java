package br.com.cesbank.cesbank.aplicacao.credito.propostacredito;

import br.com.cesbank.cesbank.dominio.credito.contratoemprestimo.*;
import br.com.cesbank.cesbank.dominio.credito.propostacredito.*;
import dev.sauloaraujo.d5.framework.aplicacao.IProjecao;
import java.math.*;
import java.time.*;
import java.util.*;

public record PropostaCreditoProjecao(
    String identificador,
    String situacao,
    String valor,
    int meses,
    String jurosMensais,
    String parcela,
    String total,
    String tarifa,
    String tributo,
    String liquido,
    String cetMensal,
    String cetAnual,
    Instant expiraEm,
    Optional<DecisaoCredito> decisao,
    List<ParcelaEmprestimo> parcelas)
    implements IProjecao<PropostaCredito> {
  public static PropostaCreditoProjecao de(PropostaCredito p) {
    var c = p.getCondicoes();
    var parcelas = CalculoPrice.cronograma(c);
    var tributo = TributoCredito.calcular(c);
    var cet = CustoEfetivoTotal.calcular(c);
    return new PropostaCreditoProjecao(
        p.getIdentificador().orElseThrow().toString(),
        p.getSituacao(),
        c.valor().toPlainString(),
        c.meses(),
        c.jurosMensais().toPlainString(),
        parcelas.getFirst().valor().toPlainString(),
        parcelas.stream()
            .map(ParcelaEmprestimo::valor)
            .reduce(BigDecimal.ZERO, BigDecimal::add)
            .toPlainString(),
        c.tarifa().toPlainString(),
        tributo.toPlainString(),
        c.valorLiquido().toPlainString(),
        cet.mensal().toPlainString(),
        cet.anual().toPlainString(),
        p.getExpiraEm(),
        p.getDecisao(),
        parcelas);
  }
}
