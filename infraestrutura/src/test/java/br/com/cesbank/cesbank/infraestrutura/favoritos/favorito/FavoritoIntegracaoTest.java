package br.com.cesbank.cesbank.infraestrutura.favoritos.favorito;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import br.com.cesbank.cesbank.dominio.favoritos.favorito.*;
import br.com.cesbank.cesbank.dominio.favoritos.favorito.spi.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.spi.IContaBancariaRepositorio;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.TipoChavePix;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.spi.*;
import java.util.*;
import org.junit.jupiter.api.Test;

class FavoritoIntegracaoTest {
  final IChavePixConsulta chaves = mock(IChavePixConsulta.class);
  final IContaBancariaRepositorio contas = mock(IContaBancariaRepositorio.class);
  final DestinoFavoritoIntegracao adaptador = new DestinoFavoritoIntegracao(chaves, contas);
  final DadosBancarios dados = DadosBancarios.cesbank("0001", "2000000001");

  DestinoFavorito banco() {
    return new DestinoFavorito(
        TipoDestinoFavorito.CONTA,
        Optional.empty(),
        Optional.empty(),
        Optional.of(dados.instituicao()),
        Optional.of(dados.agencia()),
        Optional.of(dados.numero()),
        Optional.of("52998224725"));
  }

  void contaAtiva() {
    var conta = mock(ContaBancaria.class);
    when(conta.isAtiva()).thenReturn(true);
    when(conta.getTitular()).thenReturn(new Titular("Ana da Silva", "52998224725"));
    when(contas.buscarPorDadosBancarios(dados)).thenReturn(conta);
    when(chaves.resolver(any(), anyString())).thenReturn(dados);
  }

  @Test
  void normalizaPixERetornaMesmaIdentidadeDoDestinoBancario() {
    contaAtiva();
    var pix = adaptador.validar(DestinoFavorito.pix("EMAIL", "ANA@EXEMPLO.COM"));
    var bancaria = adaptador.validar(banco());
    assertEquals("ana@exemplo.com", pix.destino().chave().orElseThrow());
    assertEquals(bancaria.identificadorDestino(), pix.identificadorDestino());
    assertEquals(Optional.of("Ana da S."), pix.nomeTitular());
    verify(chaves).resolver(TipoChavePix.EMAIL, "ana@exemplo.com");
  }

  @Test
  void cadastroBancarioValidaFormatoSemExigirExistencia() {
    assertEquals("12345678:0001:2000000001", adaptador.validar(banco()).identificadorDestino());
    verifyNoInteractions(contas, chaves);
  }

  @Test
  void revalidacaoBancariaConfirmaExistenciaEDocumento() {
    when(contas.buscarPorDadosBancarios(dados)).thenThrow(new NoSuchElementException());
    assertThrows(DestinoFavoritoInexistenteExcecao.class, () -> adaptador.revalidar(banco()));
    reset(contas);
    contaAtiva();
    assertTrue(adaptador.revalidar(banco()).nomeTitular().isPresent());
  }

  @Test
  void traduzTelefoneEAleatoriaSemAlterarContratoDoFavorito() {
    contaAtiva();
    adaptador.validar(DestinoFavorito.pix("TELEFONE", "+5511999999999"));
    adaptador.validar(DestinoFavorito.pix("ALEATORIA", "d83a8085-d6df-4d3a-9961-d42d46cacde0"));
    verify(chaves).resolver(TipoChavePix.PHONE, "+5511999999999");
    verify(chaves).resolver(TipoChavePix.EVP, "d83a8085-d6df-4d3a-9961-d42d46cacde0");
  }

  @Test
  void distingueInexistenciaDeIndisponibilidade() {
    var pix = DestinoFavorito.pix("EMAIL", "ana@exemplo.com");
    when(chaves.resolver(any(), anyString())).thenThrow(new ChavePixNaoEncontradaExcecao());
    assertThrows(DestinoFavoritoInexistenteExcecao.class, () -> adaptador.revalidar(pix));
    doThrow(new IllegalStateException("Fora do ar")).when(chaves).resolver(any(), anyString());
    assertThrows(IllegalStateException.class, () -> adaptador.revalidar(pix));
  }
}
