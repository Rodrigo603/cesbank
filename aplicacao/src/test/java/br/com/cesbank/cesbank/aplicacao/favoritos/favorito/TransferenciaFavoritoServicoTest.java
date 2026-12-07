package br.com.cesbank.cesbank.aplicacao.favoritos.favorito;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import br.com.cesbank.cesbank.dominio.favoritos.favorito.*;
import br.com.cesbank.cesbank.dominio.favoritos.favorito.spi.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.spi.IContaBancariaRepositorio;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.*;
import java.time.Instant;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class TransferenciaFavoritoServicoTest {
  final FavoritoServico favoritos = mock(FavoritoServico.class);
  final TransferenciaServico financeiro = mock(TransferenciaServico.class);
  final IDestinoFavoritoConsulta destinos = mock(IDestinoFavoritoConsulta.class);
  final IContaBancariaRepositorio contas = mock(IContaBancariaRepositorio.class);
  final TransferenciaFavoritoServico servico =
      new TransferenciaFavoritoServico(favoritos, financeiro, destinos, contas);
  final FavoritoIdentificador id = new FavoritoIdentificador("1");
  final ContaBancariaIdentificador origem = new ContaBancariaIdentificador("10");
  final DestinoValidado retrato =
      new DestinoValidado(
          DestinoFavorito.pix("EMAIL", "ana@exemplo.com"),
          "12345678:0001:2000000001",
          Optional.of("Ana"));
  final Instant agora = Instant.parse("2026-12-05T12:00:00Z");

  TransferenciaFavoritoServicoTest() {
    when(favoritos.paraUso(id)).thenReturn(retrato);
    when(favoritos.clienteAutenticado()).thenReturn("u");
    when(destinos.revalidar(retrato.destino())).thenReturn(retrato);
  }

  TransferenciaFavoritoServico.Pedido pedido(DestinoValidado confirmado) {
    return new TransferenciaFavoritoServico.Pedido(
        new IdRequisicao("d83a8085-d6df-4d3a-9961-d42d46cacde0"),
        origem,
        Dinheiro.reais("150.50"),
        confirmado,
        true);
  }

  @Test
  void delegaPreviaSemMovimentarDinheiro() {
    when(financeiro.previsualizar(any(), any()))
        .thenReturn(
            new PreviaTransferencia(
                "Ana", "***25", "12345678", TipoConta.CACC, FormaDestino.CHAVE_PIX));
    assertTrue(servico.previsualizar(id, origem, agora).recebedor().isPresent());
    verify(financeiro, never()).transferir(any(), any());
  }

  @Test
  void inexistenciaConfirmadaNoServidorInvalidaSemChamarFinanceiro() {
    when(destinos.revalidar(retrato.destino())).thenThrow(new DestinoFavoritoInexistenteExcecao());
    assertTrue(servico.transferir(id, pedido(retrato), agora).invalido());
    verify(favoritos)
        .registrarResultadoInterno(
            new ResultadoUsoFavorito("u", id, retrato.destino(), agora, true));
    verifyNoInteractions(financeiro);
  }

  @Test
  void falhaDaContaDeOrigemNaoInvalidaDestinoExistente() {
    when(financeiro.previsualizar(any(), any()))
        .thenThrow(new NoSuchElementException("Origem inexistente"));
    assertThrows(NoSuchElementException.class, () -> servico.previsualizar(id, origem, agora));
    verify(favoritos, never()).registrarResultadoInterno(any());
  }

  @Test
  void mudancaDesdePreviaExigeNovaConfirmacao() {
    var outro =
        new DestinoValidado(
            DestinoFavorito.pix("EMAIL", "outro@exemplo.com"), "outra", Optional.of("Outro"));
    assertThrows(IllegalStateException.class, () -> servico.transferir(id, pedido(outro), agora));
    verifyNoInteractions(financeiro);
  }

  @Test
  void transferenciaMantemUuidValorEResponsabilidadeFinanceiraNaF002() {
    var t = mock(Transferencia.class);
    var destinoId = new ContaBancariaIdentificador("20");
    when(t.getContaDestino()).thenReturn(destinoId);
    var conta = mock(ContaBancaria.class);
    when(conta.getDadosBancarios()).thenReturn(DadosBancarios.cesbank("0001", "2000000001"));
    when(contas.buscarPorIdentificador(destinoId)).thenReturn(conta);
    when(financeiro.transferir(any(), eq(agora))).thenReturn(t);
    assertSame(t, servico.transferir(id, pedido(retrato), agora).transferencia().orElseThrow());
    var captor = ArgumentCaptor.forClass(PedidoTransferencia.class);
    verify(financeiro).transferir(captor.capture(), eq(agora));
    assertEquals(pedido(retrato).idRequisicao(), captor.getValue().idRequisicao());
    assertEquals(Dinheiro.reais("150.50"), captor.getValue().valor());
    assertEquals(FormaDestino.CHAVE_PIX, captor.getValue().destino().forma());
    verify(contas, never()).alterar(any());
  }

  @Test
  void destinoDiferenteNoResultadoExigeRollbackDoChamador() {
    var t = mock(Transferencia.class);
    when(t.getContaDestino()).thenReturn(new ContaBancariaIdentificador("20"));
    var conta = mock(ContaBancaria.class);
    when(conta.getDadosBancarios()).thenReturn(DadosBancarios.cesbank("0001", "9999999999"));
    when(contas.buscarPorIdentificador(any())).thenReturn(conta);
    when(financeiro.transferir(any(), any())).thenReturn(t);
    assertThrows(IllegalStateException.class, () -> servico.transferir(id, pedido(retrato), agora));
  }
}
