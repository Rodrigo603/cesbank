package br.com.cesbank.cesbank.infraestrutura.documentacaobancaria.solicitacaoemissao;

import static org.junit.jupiter.api.Assertions.*;

import br.com.cesbank.cesbank.dominio.documentacaobancaria.arquivogerado.*;
import br.com.cesbank.cesbank.dominio.documentacaobancaria.solicitacaoemissao.*;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;

class EmissorArquivoTest {
  static DocumentoParaEmissao dados(TipoEmissao tipo, int quantidade, String descricao) {
    var lancamentos = new ArrayList<LancamentoDocumento>();
    for (int i = 0; i < quantidade; i++)
      lancamentos.add(
          new LancamentoDocumento(
              "t-" + i,
              Instant.parse("2026-11-29T12:00:00Z"),
              "PIX",
              NaturezaLancamento.DEBITO,
              descricao,
              "CONCLUIDA",
              new BigDecimal("100.50"),
              Optional.of(
                  new ContraparteDocumento("João da Conceição", "52998224725", "0012345-6")
                      .mascarada()),
              Optional.of("AUT-" + i)));
    return new DocumentoParaEmissao(
        "d83a8085-d6df-4d3a-9961-d42d46cacde0",
        tipo,
        Instant.parse("2026-11-30T12:00:00Z"),
        new ContaDocumento("conta1", "0001", "12345-6", "Titular de teste"),
        tipo == TipoEmissao.EXTRATO
            ? Optional.of(
                new FiltroExtrato(
                    new PeriodoExtrato(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30)),
                    Set.of("PIX"),
                    Optional.of(NaturezaLancamento.DEBITO)))
            : Optional.empty(),
        lancamentos);
  }

  @Test
  void pdfRealPaginaPreservaAcentosFiltrosEUltimoLancamento() throws Exception {
    var a =
        new EmissorArquivo()
            .gerar(
                dados(
                    TipoEmissao.EXTRATO, 100, "Descrição com acentuação e texto longo ".repeat(5)),
                FormatoArquivo.PDF);
    try (var pdf = Loader.loadPDF(a.copiarConteudo())) {
      var texto = new PDFTextStripper().getText(pdf);
      assertTrue(pdf.getNumberOfPages() > 1);
      assertTrue(texto.contains("João da Conceição"));
      assertTrue(texto.contains("t-99"));
      assertTrue(texto.contains("Total de lançamentos: 100"));
      assertTrue(texto.contains("01/11/2026"));
      assertTrue(texto.contains("***25"));
      assertFalse(texto.contains("52998224725"));
      assertFalse(texto.contains("0012345-6"));
    }
    var pasta = Path.of("target/f014-qa");
    Files.createDirectories(pasta);
    Files.write(pasta.resolve("extrato.pdf"), a.copiarConteudo());
  }

  @Test
  void csvEscapaSeparadoresAspasQuebrasEFormulas() throws Exception {
    var a =
        new EmissorArquivo()
            .gerar(
                dados(TipoEmissao.EXTRATO, 1, "=HYPERLINK(\"malicioso\");\nlinha seguinte"),
                FormatoArquivo.CSV);
    var csv = new String(a.copiarConteudo(), StandardCharsets.UTF_8);
    assertTrue(csv.startsWith("\uFEFF"));
    assertTrue(csv.contains("\"'=HYPERLINK(\"\"malicioso\"\");\nlinha seguinte\""));
    assertTrue(csv.contains("\"100.50\""));
    assertTrue(csv.contains("\"***25\""));
    assertFalse(csv.contains("52998224725"));
    assertFalse(csv.contains("0012345-6"));
    var pasta = Path.of("target/f014-qa");
    Files.createDirectories(pasta);
    Files.write(pasta.resolve("extrato.csv"), a.copiarConteudo());
  }

  @Test
  void csvPreservaConteudoCompletoEmUtf8ComBomECrlf() {
    var arquivo =
        new EmissorArquivo()
            .gerar(dados(TipoEmissao.EXTRATO, 1, "Pagamento"), FormatoArquivo.CSV);
    var esperado =
        "\uFEFF"
            + """
            "Protocolo";"Documento";"Emissão";"Conta própria";"Agência";"Titular";"Início";"Fim";"Tipos filtrados";"Natureza filtrada";"Total de lançamentos";"Transação";"Data e hora original";"Tipo";"Natureza";"Descrição";"Situação";"Valor";"Contraparte";"Documento mascarado";"Conta truncada";"Autenticação original"
            "d83a8085-d6df-4d3a-9961-d42d46cacde0";"EXTRATO";"30/11/2026 09:00:00";"12345-6";"0001";"Titular de teste";"2026-11-01";"2026-11-30";"PIX";"DEBITO";"1";"t-0";"29/11/2026 09:00:00";"PIX";"DEBITO";"Pagamento";"CONCLUIDA";"100.50";"João da Conceição";"***25";"...45-6";"AUT-0"
            """.replace("\n", "\r\n");
    assertArrayEquals(esperado.getBytes(StandardCharsets.UTF_8), arquivo.copiarConteudo());
  }

  @Test
  void segundaViaIndicaTipoENaoSubstituiDataOriginal() throws Exception {
    var a =
        new EmissorArquivo()
            .gerar(dados(TipoEmissao.SEGUNDA_VIA, 1, "Operação original"), FormatoArquivo.PDF);
    try (var pdf = Loader.loadPDF(a.copiarConteudo())) {
      var texto = new PDFTextStripper().getText(pdf);
      assertTrue(texto.contains("SEGUNDA VIA"));
      assertTrue(texto.contains("29/11/2026"));
      assertTrue(texto.contains("AUT-0"));
    }
    Files.createDirectories(Path.of("target/f014-qa"));
    Files.write(Path.of("target/f014-qa/segunda-via.pdf"), a.copiarConteudo());
  }

  @Test
  void extratoSemLancamentosAindaContemPeriodoContaETotal() throws Exception {
    var dados = dados(TipoEmissao.EXTRATO, 0, "Nenhum");
    var a = new EmissorArquivo().gerar(dados, FormatoArquivo.PDF);
    try (var pdf = Loader.loadPDF(a.copiarConteudo())) {
      var texto = new PDFTextStripper().getText(pdf);
      assertTrue(texto.contains("Total de lançamentos: 0"));
      assertTrue(texto.contains("12345-6"));
      assertTrue(texto.contains("30/11/2026"));
    }
    var csv =
        new String(
            new EmissorArquivo().gerar(dados, FormatoArquivo.CSV).copiarConteudo(),
            StandardCharsets.UTF_8);
    assertEquals(2, csv.lines().count());
    assertTrue(csv.contains("\"0\""));
  }
}
