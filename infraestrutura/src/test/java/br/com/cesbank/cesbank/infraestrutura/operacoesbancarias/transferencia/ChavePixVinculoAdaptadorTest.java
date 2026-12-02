package br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.transferencia;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.spi.IContaBancariaRepositorio;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.TipoChavePix;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.spi.ChavePixNaoEncontradaExcecao;
import java.util.*;
import org.junit.jupiter.api.Test;

class ChavePixVinculoAdaptadorTest {
  IVinculoChavePixLeituraJpa vinculos = mock(IVinculoChavePixLeituraJpa.class);
  IContaBancariaRepositorio contas = mock(IContaBancariaRepositorio.class);
  ChavePixVinculoAdaptador adaptador = new ChavePixVinculoAdaptador(vinculos, contas);
  DadosBancarios dados = DadosBancarios.cesbank("0001", "2000000001");

  ContaBancaria conta() {
    return new ContaBancaria(
        Optional.of(new ContaBancariaIdentificador("4")),
        "maria",
        dados,
        TipoConta.CACC,
        new Titular("Maria Souza de Oliveira", "12345678901"),
        true,
        Dinheiro.reais("0.00"),
        Dinheiro.reais("0.00"),
        LimitesTransferencia.maximos(),
        Optional.empty());
  }

  @Test
  void resolveChaveAtivaParaOsDadosBancariosDaConta() {
    when(vinculos.contasComChaveAtiva("EMAIL:maria@exemplo.com")).thenReturn(List.of("4"));
    when(contas.buscarPorIdentificador(new ContaBancariaIdentificador("4"))).thenReturn(conta());
    assertEquals(dados, adaptador.resolver(TipoChavePix.EMAIL, "Maria@Exemplo.com"));
  }

  @Test
  void converteTelefoneEAleatoriaParaOsTiposDoCadastro() {
    when(vinculos.contasComChaveAtiva("TELEFONE:+5581999998888")).thenReturn(List.of("4"));
    when(contas.buscarPorIdentificador(new ContaBancariaIdentificador("4"))).thenReturn(conta());
    assertEquals(dados, adaptador.resolver(TipoChavePix.PHONE, "+5581999998888"));
  }

  @Test
  void chaveSemVinculoAtivoNaoEEncontrada() {
    when(vinculos.contasComChaveAtiva(anyString())).thenReturn(List.of());
    assertThrows(
        ChavePixNaoEncontradaExcecao.class,
        () -> adaptador.resolver(TipoChavePix.EMAIL, "ninguem@exemplo.com"));
  }
}
