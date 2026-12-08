package br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.contabancaria;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.limitesconta.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.limitesconta.spi.ILimitesContaRepositorio;
import java.util.*;
import org.junit.jupiter.api.Test;

class LimitesVigentesF7AdaptadorTest {
  ILimitesContaRepositorio repositorio = mock(ILimitesContaRepositorio.class);
  LimitesVigentesF7Adaptador adaptador = new LimitesVigentesF7Adaptador(repositorio);
  ContaBancariaIdentificador id = new ContaBancariaIdentificador("7");

  ContaBancaria conta() {
    return new ContaBancaria(
        Optional.of(id),
        "u",
        DadosBancarios.cesbank("0001", "1000000001"),
        TipoConta.CACC,
        new Titular("Ulisses Demonstração", "52998224725"),
        true,
        Dinheiro.reais("100.00"),
        Dinheiro.reais("0.00"),
        LimitesTransferencia.maximos(),
        Optional.empty());
  }

  LimitesConta registro(String cliente, String diario, String porTransacao, String noturno) {
    return new LimitesConta(
        Optional.of(new LimitesContaIdentificador("1")),
        id,
        new ClienteLimites(cliente),
        new ValoresLimites(
            Dinheiro.reais(diario),
            Dinheiro.reais(porTransacao),
            Dinheiro.reais(noturno),
            Dinheiro.reais("1000.00")),
        List.of());
  }

  @Test
  void usaOsValoresVigentesDaConfiguracaoDeLimites() {
    when(repositorio.buscarPorConta(id)).thenReturn(registro("u", "3000.00", "500.00", "200.00"));
    var limites = adaptador.consultar(conta()).orElseThrow();
    assertEquals(Dinheiro.reais("3000.00"), limites.diario());
    assertEquals(Dinheiro.reais("500.00"), limites.porTransacao());
    assertEquals(Dinheiro.reais("200.00"), limites.noturno());
  }

  @Test
  void valoresAcimaDosTetosDaTransferenciaSaoLimitados() {
    when(repositorio.buscarPorConta(id))
        .thenReturn(registro("u", "50000.00", "15000.00", "3000.00"));
    assertEquals(LimitesTransferencia.maximos(), adaptador.consultar(conta()).orElseThrow());
  }

  @Test
  void contaSemConfiguracaoUsaOsLimitesDaPropriaConta() {
    when(repositorio.buscarPorConta(id)).thenThrow(new NoSuchElementException());
    assertTrue(adaptador.consultar(conta()).isEmpty());
  }

  @Test
  void configuracaoDeOutroClienteNaoEUsada() {
    when(repositorio.buscarPorConta(id)).thenReturn(registro("maria", "300.00", "200.00", "100.00"));
    assertTrue(adaptador.consultar(conta()).isEmpty());
  }
}
