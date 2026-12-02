package br.com.cesbank.cesbank.dominio.documentacaobancaria.solicitacaoemissao;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import br.com.cesbank.cesbank.dominio.documentacaobancaria.arquivogerado.*;
import io.cucumber.java.pt.*;
import java.time.*;
import java.util.*;

public class SolicitacaoEmissaoStepDefinitions {
  SolicitacaoEmissaoServicoTest.Cenario c;
  RuntimeException erro;
  DocumentoParaEmissao previa;

  @Dado("um cliente autenticado com conta própria e operações consultáveis")
  public void preparar() {
    c = new SolicitacaoEmissaoServicoTest.Cenario();
  }

  void recusar(Optional<LocalDate> inicio, Optional<LocalDate> fim) {
    try {
      c.servico.exportar(
          new PedidoExtrato("conta1", inicio, fim, Set.of(), Optional.empty(), FormatoArquivo.CSV),
          c.agora,
          30);
    } catch (RuntimeException e) {
      erro = e;
    }
  }

  @Quando("informo somente a data inicial")
  public void umaData() {
    recusar(Optional.of(LocalDate.of(2026, 11, 1)), Optional.empty());
  }

  @Quando("informo um período invertido")
  public void invertido() {
    recusar(Optional.of(LocalDate.of(2026, 11, 30)), Optional.of(LocalDate.of(2026, 11, 1)));
  }

  @Quando("informo início anterior à janela permitida")
  public void antigo() {
    recusar(Optional.of(LocalDate.of(2025, 11, 29)), Optional.of(LocalDate.of(2026, 11, 30)));
  }

  @Então("o pedido é recusado antes de registrar solicitação")
  public void recusado() {
    assertNotNull(erro);
    verify(c.repo, never()).incluir(any());
    verifyNoInteractions(c.emissor, c.arquivos);
  }

  @Quando("visualizo o extrato sem datas")
  public void semDatas() {
    previa =
        c.servico.visualizarExtrato(
            new PedidoExtrato(
                "conta1",
                Optional.empty(),
                Optional.empty(),
                Set.of(),
                Optional.empty(),
                FormatoArquivo.CSV),
            c.agora);
  }

  @Então("os filtros efetivos abrangem os últimos doze meses")
  public void janela() {
    assertEquals(
        new PeriodoExtrato(LocalDate.of(2025, 11, 30), LocalDate.of(2026, 11, 30)),
        previa.filtro().orElseThrow().periodo());
    verify(c.repo, never()).incluir(any());
  }

  @Quando("visualizo e exporto apenas débitos Pix do período")
  public void visualizarExportar() {
    previa = c.servico.visualizarExtrato(c.pedido(FormatoArquivo.CSV), c.agora);
    c.exportar();
  }

  @Então("os lançamentos e filtros enviados à geração são os mesmos da visualização")
  public void mesmosFiltros() {
    assertEquals(previa.filtro(), c.documento.filtro());
    assertEquals(previa.lancamentos(), c.documento.lancamentos());
    assertEquals(1, previa.lancamentos().size());
  }

  @Quando("exporto o extrato em CSV")
  public void exportar() {
    c.exportar();
  }

  @Então("há solicitação com protocolo formato e arquivo disponível")
  public void registrado() {
    assertNotNull(UUID.fromString(c.salvo.getProtocolo()));
    assertEquals(FormatoArquivo.CSV, c.salvo.getFormato());
    assertEquals(c.agora, c.salvo.getSolicitadoEm());
    assertTrue(c.salvo.disponivel(c.agora));
  }

  @Então("documento e conta de terceiros não aparecem completos")
  public void mascarado() {
    var contraparte = c.documento.lancamentos().getFirst().contraparte().orElseThrow();
    assertEquals("***25", contraparte.documento());
    assertEquals("...45-6", contraparte.conta());
    assertEquals(contraparte, previa.lancamentos().getFirst().contraparte().orElseThrow());
  }

  @Quando("solicito a segunda via de uma operação")
  public void segundaVia() {
    c.servico.segundaVia(new PedidoSegundaVia("conta1", "t1", FormatoArquivo.PDF), c.agora, 30);
  }

  @Então("a geração indica segunda via e preserva os dados originais")
  public void original() {
    assertEquals(TipoEmissao.SEGUNDA_VIA, c.documento.tipo());
    var l = c.documento.lancamentos().getFirst();
    assertEquals(c.operacao.instante(), l.instante());
    assertEquals(c.operacao.valor(), l.valor());
    assertEquals(c.operacao.autenticacao(), l.autenticacao());
    assertEquals("52998224725", c.operacao.contraparte().orElseThrow().documento());
    verify(c.transacoes).comprovante("cliente1", "conta1", "t1");
  }

  @Quando("o prazo de disponibilidade termina")
  public void termina() {
    when(c.repo.vencidas(c.salvo.getExpiraEm(), 100)).thenReturn(List.of(c.id));
  }

  @Então("o download é impedido e o descarte preserva o histórico")
  public void expirado() {
    var protocolo = c.salvo.getProtocolo();
    assertThrows(ArquivoExpiradoExcecao.class, () -> c.servico.baixar(c.id, c.salvo.getExpiraEm()));
    c.servico.descartarExpirados(c.salvo.getExpiraEm());
    assertTrue(c.arquivo.isDescartado());
    assertEquals(SituacaoEmissao.EXPIRADA, c.salvo.getSituacao());
    assertEquals(protocolo, c.salvo.getProtocolo());
    verify(c.repo, never()).excluir(any());
  }
}
