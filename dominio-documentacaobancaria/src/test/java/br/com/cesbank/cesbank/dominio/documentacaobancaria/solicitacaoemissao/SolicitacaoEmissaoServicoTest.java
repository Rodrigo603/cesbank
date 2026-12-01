package br.com.cesbank.cesbank.dominio.documentacaobancaria.solicitacaoemissao;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import br.com.cesbank.cesbank.dominio.documentacaobancaria.arquivogerado.*;
import br.com.cesbank.cesbank.dominio.documentacaobancaria.arquivogerado.spi.*;
import br.com.cesbank.cesbank.dominio.documentacaobancaria.solicitacaoemissao.spi.*;
import dev.sauloaraujo.d5.framework.dominio.spi.*;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;

class SolicitacaoEmissaoServicoTest {
  static class Cenario {
    ISolicitacaoEmissaoRepositorio repo = mock(ISolicitacaoEmissaoRepositorio.class);
    IArquivoGeradoRepositorio arquivos = mock(IArquivoGeradoRepositorio.class);
    IContaDocumentoConsulta contas = mock(IContaDocumentoConsulta.class);
    ITransacoesDocumentoConsulta transacoes = mock(ITransacoesDocumentoConsulta.class);
    IEmissorArquivo emissor = mock(IEmissorArquivo.class);
    ISegurancaServico seguranca = mock(ISegurancaServico.class);
    Instant agora = Instant.parse("2026-11-30T12:00:00Z");
    SolicitacaoEmissaoIdentificador id = new SolicitacaoEmissaoIdentificador("1");
    ArquivoGeradoIdentificador arquivoId = new ArquivoGeradoIdentificador("1");
    ContaDocumento conta = new ContaDocumento("conta1", "0001", "12345-6", "Titular");
    LancamentoDocumento operacao =
        operacao("t1", "PIX", NaturezaLancamento.DEBITO, agora.minusSeconds(86400));
    SolicitacaoEmissao salvo;
    ArquivoGerado arquivo;
    DocumentoParaEmissao documento;
    SolicitacaoEmissaoServico servico;

    Cenario() {
      when(seguranca.possuiAutorizacao(anyString())).thenReturn(true);
      when(contas.propria("cliente1", "conta1")).thenReturn(conta);
      when(transacoes.tiposDisponiveis()).thenReturn(Set.of("PIX", "TRANSFERENCIA"));
      when(transacoes.extrato(anyString(), anyString(), any()))
          .thenReturn(
              List.of(
                  operacao,
                  operacao(
                      "t2",
                      "TRANSFERENCIA",
                      NaturezaLancamento.CREDITO,
                      agora.minusSeconds(172800)),
                  operacao(
                      "t3",
                      "PIX",
                      NaturezaLancamento.DEBITO,
                      Instant.parse("2025-11-29T12:00:00Z"))));
      when(transacoes.comprovante("cliente1", "conta1", "t1"))
          .thenReturn(new ComprovanteOriginal(conta, operacao));
      when(repo.incluir(any()))
          .thenAnswer(
              i -> {
                var s = (SolicitacaoEmissao) i.getArgument(0);
                salvo =
                    new SolicitacaoEmissao(
                        Optional.of(id),
                        s.getProtocolo(),
                        s.getCliente(),
                        s.getConta(),
                        s.getTipo(),
                        s.getFormato(),
                        s.getFiltro(),
                        s.getTransacao(),
                        s.getSolicitadoEm(),
                        s.getExpiraEm(),
                        s.getSituacao(),
                        s.getArquivo(),
                        s.getFalha());
                when(repo.buscarPorIdentificador(id)).thenAnswer(x -> salvo);
                return salvo;
              });
      when(emissor.gerar(any(), any()))
          .thenAnswer(
              i -> {
                documento = i.getArgument(0);
                return ArquivoGerado.novo(
                    i.getArgument(1), "arquivo".getBytes(StandardCharsets.UTF_8));
              });
      when(arquivos.incluir(any()))
          .thenAnswer(
              i -> {
                ArquivoGerado a = i.getArgument(0);
                arquivo =
                    new ArquivoGerado(
                        Optional.of(arquivoId), a.getFormato(), Optional.of(a.copiarConteudo()));
                when(arquivos.buscarPorIdentificador(arquivoId)).thenAnswer(x -> arquivo);
                return arquivo;
              });
      servico = servico("cliente1");
    }

    SolicitacaoEmissaoServico servico(String cliente) {
      return new SolicitacaoEmissaoServico(
          seguranca,
          repo,
          arquivos,
          Optional.of(() -> cliente),
          Optional.of(contas),
          Optional.of(transacoes),
          Optional.of(emissor));
    }

    PedidoExtrato pedido(FormatoArquivo formato) {
      return new PedidoExtrato(
          "conta1",
          Optional.of(LocalDate.of(2026, 11, 1)),
          Optional.of(LocalDate.of(2026, 11, 30)),
          Set.of("PIX"),
          Optional.of(NaturezaLancamento.DEBITO),
          formato);
    }

    SolicitacaoEmissao exportar() {
      return servico.exportar(pedido(FormatoArquivo.CSV), agora, 30);
    }

    static LancamentoDocumento operacao(
        String id, String tipo, NaturezaLancamento natureza, Instant instante) {
      return new LancamentoDocumento(
          id,
          instante,
          tipo,
          natureza,
          "Descrição original",
          "CONCLUIDA",
          new BigDecimal("100.50"),
          Optional.of(new ContraparteDocumento("Contraparte", "52998224725", "0012345-6")),
          Optional.of("AUT-ORIGINAL"));
    }
  }

  @Test
  void anoBissextoELimiteInclusivoNaoQuebramPeriodoPadrao() {
    var p = PeriodoExtrato.de(Optional.empty(), Optional.empty(), LocalDate.of(2024, 2, 29));
    assertEquals(LocalDate.of(2023, 2, 28), p.inicio());
    assertEquals(LocalDate.of(2024, 2, 29), p.fim());
    assertThrows(
        IllegalArgumentException.class,
        () -> new PeriodoExtrato(LocalDate.of(2025, 11, 29), LocalDate.of(2026, 11, 30)));
  }

  @Test
  void tipoDesconhecidoEContaAlheiaNaoGeramPedidoAceito() {
    var c = new Cenario();
    var p =
        new PedidoExtrato(
            "conta1",
            Optional.empty(),
            Optional.empty(),
            Set.of("INVENTADO"),
            Optional.empty(),
            FormatoArquivo.PDF);
    assertThrows(IllegalArgumentException.class, () -> c.servico.exportar(p, c.agora, 30));
    when(c.contas.propria("cliente1", "conta1"))
        .thenThrow(new NoSuchElementException("Conta inexistente"));
    assertThrows(NoSuchElementException.class, () -> c.exportar());
    verify(c.repo, never()).incluir(any());
    verifyNoInteractions(c.emissor, c.arquivos);
  }

  @Test
  void outroClienteNaoConsultaNemBaixaArquivo() {
    var c = new Cenario();
    c.exportar();
    assertThrows(NoSuchElementException.class, () -> c.servico("terceiro").buscar(c.id));
    assertThrows(NoSuchElementException.class, () -> c.servico("terceiro").baixar(c.id, c.agora));
    verify(c.arquivos, never()).buscarPorIdentificador(any());
  }

  @Test
  void crudGenericoNaoAceitaTitularidadeEstadoOuExclusao() {
    var c = new Cenario();
    var s = c.exportar();
    assertThrows(NaoAutorizadoExcecao.class, () -> c.servico.incluir(s));
    assertThrows(NaoAutorizadoExcecao.class, () -> c.servico.alterar(s));
    assertThrows(NaoAutorizadoExcecao.class, () -> c.servico.excluir(c.id));
    verify(c.repo, never()).excluir(any());
  }

  @Test
  void falhaDeGeracaoPreservaPedidoSemArquivoNemMensagemSensivel() {
    var c = new Cenario();
    doThrow(new IllegalStateException("documento secreto 52998224725"))
        .when(c.emissor)
        .gerar(any(), any());
    var s = c.exportar();
    assertEquals(SituacaoEmissao.FALHADA, s.getSituacao());
    assertTrue(s.getArquivo().isEmpty());
    assertFalse(s.getFalha().orElseThrow().contains("52998224725"));
    verifyNoInteractions(c.arquivos);
    verify(c.repo).alterar(s);
  }

  @Test
  void downloadReutilizaArquivoSemConsultarOuGerarNovamente() {
    var c = new Cenario();
    c.exportar();
    byte[] bytes = c.servico.baixar(c.id, c.agora.plusSeconds(1)).copiarConteudo();
    bytes[0] = 0;
    assertEquals(
        "arquivo",
        new String(
            c.servico.baixar(c.id, c.agora.plusSeconds(2)).copiarConteudo(),
            StandardCharsets.UTF_8));
    verify(c.emissor, times(1)).gerar(any(), any());
  }

  @Test
  void segundaViaPermiteOperacaoAntigaSemMudarDatasOuAutenticacao() {
    var c = new Cenario();
    var antiga =
        Cenario.operacao(
            "t1", "PIX", NaturezaLancamento.DEBITO, Instant.parse("2020-01-01T12:00:00Z"));
    when(c.transacoes.comprovante("cliente1", "conta1", "t1"))
        .thenReturn(new ComprovanteOriginal(c.conta, antiga));
    c.servico.segundaVia(new PedidoSegundaVia("conta1", "t1", FormatoArquivo.PDF), c.agora, 30);
    assertEquals(antiga.instante(), c.documento.lancamentos().getFirst().instante());
    assertEquals(antiga.autenticacao(), c.documento.lancamentos().getFirst().autenticacao());
    assertEquals("52998224725", antiga.contraparte().orElseThrow().documento());
    assertTrue(c.documento.filtro().isEmpty());
  }

  @Test
  void descarteNaoApagaRegistroERepeticaoNaoReprocessa() {
    var c = new Cenario();
    var s = c.exportar();
    when(c.repo.vencidas(s.getExpiraEm(), 100)).thenReturn(List.of(c.id));
    c.servico.descartarExpirados(s.getExpiraEm());
    c.servico.descartarExpirados(s.getExpiraEm());
    assertEquals(SituacaoEmissao.EXPIRADA, s.getSituacao());
    assertTrue(c.arquivo.isDescartado());
    verify(c.arquivos, times(1)).alterar(c.arquivo);
    verify(c.repo, never()).excluir(any());
    verify(c.arquivos, never()).excluir(any());
  }

  @Test
  void referenciasCurtasNuncaSaoExpostasCompletas() {
    var curto = new ContraparteDocumento("Nome", "12", "1234").mascarada();
    assertEquals("**", curto.documento());
    assertEquals("***", curto.conta());
  }

  @Test
  void ausenciaDeIntegracaoNaoFabricaIdentidade() {
    var c = new Cenario();
    var s =
        new SolicitacaoEmissaoServico(
            c.seguranca,
            c.repo,
            c.arquivos,
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty());
    assertThrows(
        IllegalStateException.class, () -> s.exportar(c.pedido(FormatoArquivo.CSV), c.agora, 30));
    verifyNoInteractions(c.repo);
  }
}
