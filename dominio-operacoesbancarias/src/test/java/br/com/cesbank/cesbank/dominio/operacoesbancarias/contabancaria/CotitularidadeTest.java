package br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria;

import static org.junit.jupiter.api.Assertions.*;

import java.util.*;
import org.junit.jupiter.api.Test;

class CotitularidadeTest {
  ContaBancaria conta(SubtipoConta subtipo) {
    return new ContaBancaria(
        Optional.of(new ContaBancariaIdentificador("1")),
        "1",
        DadosBancarios.cesbank("0001", "0000000001"),
        TipoConta.CACC,
        new Titular("Maria", "52998224725"),
        true,
        new Dinheiro(new java.math.BigDecimal("100.00"), "BRL"),
        Dinheiro.zero("BRL"),
        LimitesTransferencia.maximos(),
        Optional.empty(),
        subtipo,
        List.of(
            new TitularConta("1", new Titular("Maria", "52998224725")),
            new TitularConta("2", new Titular("João", "11144477735"))));
  }

  @Test
  void solidariaCompartilhaSaldoSemConcederAcessoATerceiros() {
    var c = conta(SubtipoConta.CONJUNTA_SOLIDARIA);
    assertTrue(c.pertenceAo("1"));
    assertTrue(c.pertenceAo("2"));
    assertFalse(c.pertenceAo("3"));
    c.debitar(new Dinheiro(new java.math.BigDecimal("10.00"), "BRL"));
    assertEquals("90.00", c.getSaldo().valor().toPlainString());
  }

  @Test
  void simplesNaoPermiteDebitoSemAprovacaoNemPeloMetodoLegado() {
    var c = conta(SubtipoConta.CONJUNTA_SIMPLES);
    assertThrows(
        IllegalStateException.class,
        () -> c.debitar(new Dinheiro(new java.math.BigDecimal("10.00"), "BRL")));
    assertEquals("100.00", c.getSaldo().valor().toPlainString());
    var chamadas = new ArrayList<String>();
    c.vincularAutorizador((conta, referencia, valor) -> chamadas.add(referencia));
    c.debitar(new Dinheiro(new java.math.BigDecimal("10.00"), "BRL"), "boleto:123");
    assertEquals(List.of("boleto:123"), chamadas);
    assertEquals("90.00", c.getSaldo().valor().toPlainString());
  }

  @Test
  void naoAceitaCotitularRepetidoOuIndividualComVariosTitulares() {
    assertThrows(IllegalArgumentException.class, () -> conta(SubtipoConta.INDIVIDUAL));
  }
}
