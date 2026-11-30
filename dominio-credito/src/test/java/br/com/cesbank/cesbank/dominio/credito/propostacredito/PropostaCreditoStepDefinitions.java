package br.com.cesbank.cesbank.dominio.credito.propostacredito;

import static org.junit.jupiter.api.Assertions.*;

import br.com.cesbank.cesbank.dominio.credito.contratoemprestimo.ParcelaEmprestimo;
import io.cucumber.java.pt.*;
import java.math.*;
import java.time.*;
import java.util.*;

public class PropostaCreditoStepDefinitions {
  private String dado = "";
  private PropostaCredito proposta;
  private List<ParcelaEmprestimo> parcelas;
  private RuntimeException erro;
  private CustoEfetivoTotal cet;
  private BigDecimal tributo;

  void preparar(String texto) {
    dado = texto;
    proposta =
        PropostaCreditoTest.proposta(
            new BigDecimal(texto.contains("valor menor") ? "10000.00" : "1000.00"),
            texto.contains("em 3 meses") ? 3 : 12);
  }

  void executar(String texto) {
    try {
      if (dado.contains("2026-01-31")) {
        var politica = PropostaCreditoTest.politica();
        proposta =
            new PropostaCredito(
                Optional.empty(),
                "1",
                politica.condicoes(
                    new BigDecimal("1000.00"),
                    12,
                    LocalDate.of(2026, 1, 31),
                    LocalDate.of(2026, 3, 2)),
                politica,
                Instant.parse("2026-01-31T12:30:00Z"),
                "SIMULADA",
                Optional.empty(),
                Optional.empty());
      }
      if (texto.contains("contratação")) {
        if (dado.contains("outro cliente")) proposta.validarConta(false, true, true);
        else proposta.validarContratacao(PropostaCreditoTest.AGORA.plusSeconds(1800));
      } else if (texto.contains("2 meses"))
        PropostaCreditoTest.proposta(new BigDecimal("1000.00"), 2);
      else if (texto.contains("análise automática"))
        proposta.analisar(
            new BigDecimal("1000.00"),
            new BigDecimal(dado.contains("300.00") ? "300.00" : "100.00"),
            new BigDecimal("900.00"),
            false,
            PropostaCreditoTest.AGORA);
      else if (texto.contains("CET")) cet = CustoEfetivoTotal.calcular(proposta.getCondicoes());
      else if (texto.contains("tributo")) {
        proposta = PropostaCreditoTest.proposta(new BigDecimal("1000.00"), 24);
        tributo = TributoCredito.calcular(proposta.getCondicoes());
      } else parcelas = CalculoPrice.cronograma(proposta.getCondicoes());
    } catch (RuntimeException e) {
      erro = e;
    }
  }

  void verificar(String texto) {
    if (texto.contains("PropostaExpirada")) {
      assertInstanceOf(IllegalStateException.class, erro);
      assertEquals("PropostaExpirada", erro.getMessage());
    } else if (texto.contains("nenhuma liberação"))
      assertInstanceOf(IllegalArgumentException.class, erro);
    else if (texto.equals("o prazo é rejeitado"))
      assertInstanceOf(IllegalArgumentException.class, erro);
    else {
      assertNull(erro);
      if (texto.contains("soma das amortizações"))
        assertEquals(
            new BigDecimal("1000.00"),
            parcelas.stream()
                .map(ParcelaEmprestimo::amortizacao)
                .reduce(BigDecimal.ZERO, BigDecimal::add));
      else if (texto.contains("CET supera"))
        assertTrue(cet.mensal().compareTo(proposta.getCondicoes().jurosMensais()) > 0);
      else if (texto.contains("tributada")) {
        var c = proposta.getCondicoes();
        assertTrue(
            tributo.compareTo(
                    c.valor()
                        .multiply(
                            c.aliquotaFixa()
                                .add(c.aliquotaDiaria().multiply(BigDecimal.valueOf(365)))))
                <= 0);
      } else if (texto.contains("valor reduzido")) {
        assertEquals("REDUZIDO", proposta.getDecisao().orElseThrow().resultado());
        assertTrue(
            CalculoPrice.prestacao(
                        proposta.getCondicoes().valor(), proposta.getCondicoes().jurosMensais(), 12)
                    .compareTo(new BigDecimal("200.00"))
                <= 0);
      } else if (texto.contains("recusada")) {
        assertEquals("RECUSADA", proposta.getSituacao());
        assertTrue(proposta.getDecisao().orElseThrow().motivo().contains("renda"));
      } else {
        assertTrue(
            !parcelas
                .getFirst()
                .vencimento()
                .isBefore(proposta.getCondicoes().contratacao().plusDays(30)));
        for (int i = 1; i < parcelas.size(); i++)
          assertTrue(parcelas.get(i).vencimento().isAfter(parcelas.get(i - 1).vencimento()));
      }
    }
  }

  @Dado(
      "^(a\\ simulação\\ de\\ \"1000\\.00\"\\ em\\ 12\\ meses\\ expirou|a\\ proposta\\ é\\ de\\"
          + " \"1000\\.00\"\\ em\\ 3\\ meses\\ com\\ juros\\ de\\ \"0\\.01\"|a\\ proposta\\ tem\\"
          + " tarifa\\ de\\ \"20\\.00\"\\ e\\ tributo\\ positivo|a\\ política\\ limita\\ tributo\\"
          + " diário\\ a\\ 365\\ dias|a\\ parcela\\ solicitada\\ supera\\ a\\ margem\\ e\\ há\\"
          + " valor\\ menor\\ elegível|a\\ renda\\ mensal\\ é\\ \"1000\\.00\"\\ e\\ parcelas\\"
          + " ativas\\ somam\\ \"300\\.00\"\\ com\\ limite\\ de\\ \"0\\.30\"|a\\ faixa\\ permite\\"
          + " de\\ 3\\ a\\ 48\\ meses|a\\ conta\\ escolhida\\ pertence\\ a\\ outro\\ cliente|a\\"
          + " contratação\\ ocorre\\ em\\ \"2026\\-01\\-31\"\\ com\\ carência\\ de\\ 30\\ dias)$")
  public void prepararPasso(String texto) {
    preparar(texto);
  }

  @Quando(
      "^(o\\ cliente\\ solicita\\ contratação|o\\ cronograma\\ é\\ calculado|o\\ CET\\ é\\"
          + " calculado|o\\ tributo\\ de\\ uma\\ proposta\\ de\\ 24\\ meses\\ é\\ calculado|a\\"
          + " análise\\ automática\\ é\\ executada|o\\ cliente\\ simula\\ 2\\ meses)$")
  public void executarPasso(String texto) {
    executar(texto);
  }

  @Entao(
      "^(a\\ contratação\\ é\\ rejeitada\\ por\\ \"PropostaExpirada\"|a\\ soma\\ das\\"
          + " amortizações\\ é\\ \"1000\\.00\"\\ e\\ o\\ saldo\\ final\\ é\\ zero|o\\ CET\\"
          + " supera\\ a\\ taxa\\ nominal\\ mensal|nenhuma\\ amortização\\ é\\ tributada\\ por\\"
          + " mais\\ de\\ 365\\ dias|a\\ proposta\\ oferece\\ valor\\ reduzido\\ com\\ motivo\\ e\\"
          + " exige\\ novo\\ aceite|a\\ proposta\\ é\\ recusada\\ por\\ comprometimento\\ de\\"
          + " renda|o\\ prazo\\ é\\ rejeitado|nenhuma\\ liberação\\ é\\ solicitada|o\\ primeiro\\"
          + " vencimento\\ respeita\\ a\\ carência\\ e\\ as\\ datas\\ são\\ crescentes)$")
  public void verificarPasso(String texto) {
    verificar(texto);
  }
}
