package br.com.cesbank.cesbank.infraestrutura.documentacaobancaria.solicitacaoemissao;

import br.com.cesbank.cesbank.dominio.documentacaobancaria.arquivogerado.*;
import br.com.cesbank.cesbank.dominio.documentacaobancaria.solicitacaoemissao.*;
import br.com.cesbank.cesbank.dominio.documentacaobancaria.solicitacaoemissao.spi.IEmissorArquivo;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.*;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType0Font;

public final class EmissorArquivo implements IEmissorArquivo {
  private static final int TAMANHO_FONTE = 10;
  private static final int LARGURA_UTIL = 510;
  private static final int LINHAS_POR_PAGINA = 48;
  private static final DateTimeFormatter HORARIO =
      DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss").withZone(PeriodoExtrato.FUSO);
  private final ICodificadorCelulaCsv codificador;

  public EmissorArquivo() {
    this(new CodificadorCelulaCsvSeguro(new CodificadorCelulaCsv()));
  }

  EmissorArquivo(ICodificadorCelulaCsv codificador) {
    this.codificador = Objects.requireNonNull(codificador);
  }

  @Override
  public ArquivoGerado gerar(DocumentoParaEmissao dados, FormatoArquivo formato) {
    Objects.requireNonNull(dados);
    Objects.requireNonNull(formato);
    return ArquivoGerado.novo(formato, formato == FormatoArquivo.CSV ? csv(dados) : pdf(dados));
  }

  private static String titulo(DocumentoParaEmissao documento) {
    return documento.tipo() == TipoEmissao.EXTRATO ? "EXTRATO" : "SEGUNDA VIA DE COMPROVANTE";
  }

  private static String tipos(DocumentoParaEmissao documento) {
    return documento
        .filtro()
        .map(f -> f.tipos().isEmpty() ? "Todos" : String.join(", ", new TreeSet<>(f.tipos())))
        .orElse("Operação original");
  }

  private static String natureza(DocumentoParaEmissao documento) {
    return documento.tipo() == TipoEmissao.SEGUNDA_VIA
        ? documento.lancamentos().getFirst().natureza().name()
        : documento.filtro().flatMap(FiltroExtrato::natureza).map(Enum::name).orElse("Todas");
  }

  private static String inicio(DocumentoParaEmissao documento) {
    return documento
        .filtro()
        .map(f -> f.periodo().inicio().toString())
        .orElseGet(
            () ->
                documento
                    .lancamentos()
                    .getFirst()
                    .instante()
                    .atZone(PeriodoExtrato.FUSO)
                    .toLocalDate()
                    .toString());
  }

  private static String fim(DocumentoParaEmissao documento) {
    return documento
        .filtro()
        .map(f -> f.periodo().fim().toString())
        .orElseGet(() -> inicio(documento));
  }

  private byte[] csv(DocumentoParaEmissao documento) {
    var linhas = new ArrayList<List<String>>();
    var cabecalho =
        List.of(
            "Protocolo",
            "Documento",
            "Emissão",
            "Conta própria",
            "Agência",
            "Titular",
            "Início",
            "Fim",
            "Tipos filtrados",
            "Natureza filtrada",
            "Total de lançamentos",
            "Transação",
            "Data e hora original",
            "Tipo",
            "Natureza",
            "Descrição",
            "Situação",
            "Valor",
            "Contraparte",
            "Documento mascarado",
            "Conta truncada",
            "Autenticação original");
    linhas.add(cabecalho);

    var metadados =
        List.of(
            documento.protocolo(),
            titulo(documento),
            HORARIO.format(documento.emitidoEm()),
            documento.conta().numero(),
            documento.conta().agencia(),
            documento.conta().titular(),
            inicio(documento),
            fim(documento),
            tipos(documento),
            natureza(documento),
            Integer.toString(documento.lancamentos().size()));
    for (var l : documento.lancamentos()) {
      var linha = new ArrayList<>(metadados);
      linha.addAll(
          List.of(
              l.identificador(),
              HORARIO.format(l.instante()),
              l.tipo(),
              l.natureza().name(),
              l.descricao(),
              l.situacao(),
              l.valor().toPlainString(),
              l.contraparte().map(ContraparteDocumento::nome).orElse(""),
              l.contraparte().map(ContraparteDocumento::documento).orElse(""),
              l.contraparte().map(ContraparteDocumento::conta).orElse(""),
              l.autenticacao().orElse("")));
      linhas.add(linha);
    }
    if (documento.lancamentos().isEmpty()) {
      var vazia = new ArrayList<>(metadados);
      while (vazia.size() < cabecalho.size()) vazia.add("");
      linhas.add(vazia);
    }
    var resultado = new StringBuilder("\uFEFF");
    for (var linha : linhas)
      resultado
          .append(
              linha.stream()
                  .map(codificador::codificar)
                  .collect(java.util.stream.Collectors.joining(";")))
          .append("\r\n");
    return resultado.toString().getBytes(StandardCharsets.UTF_8);
  }

  private static List<String> texto(DocumentoParaEmissao documento) {
    var linhasTexto = new ArrayList<String>();
    linhasTexto.add("Emitido em: " + HORARIO.format(documento.emitidoEm()));
    linhasTexto.add("Titular: " + documento.conta().titular());
    linhasTexto.add(
        "Agência: "
            + documento.conta().agencia()
            + " | Conta própria: "
            + documento.conta().numero());
    var dataBr = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    linhasTexto.add(
        "Período: "
            + java.time.LocalDate.parse(inicio(documento)).format(dataBr)
            + " a "
            + java.time.LocalDate.parse(fim(documento)).format(dataBr));
    linhasTexto.add("Tipos: " + tipos(documento) + " | Natureza: " + natureza(documento));
    linhasTexto.add("Total de lançamentos: " + documento.lancamentos().size());
    linhasTexto.add("");
    for (var l : documento.lancamentos()) {
      linhasTexto.add(
          HORARIO.format(l.instante())
              + " | "
              + l.tipo()
              + " | "
              + l.natureza()
              + " | R$ "
              + l.valor().toPlainString().replace('.', ','));
      linhasTexto.add("Transação: " + l.identificador() + " | Situação: " + l.situacao());
      linhasTexto.add("Descrição: " + l.descricao());
      l.contraparte()
          .ifPresent(
              c ->
                  linhasTexto.add(
                      "Contraparte: "
                          + c.nome()
                          + " | Documento: "
                          + c.documento()
                          + " | Conta: "
                          + c.conta()));
      l.autenticacao().ifPresent(a -> linhasTexto.add("Autenticação original: " + a));
      linhasTexto.add("");
    }
    if (documento.lancamentos().isEmpty())
      linhasTexto.add("Nenhum lançamento para os filtros informados.");
    return linhasTexto;
  }

  private static List<String> quebrar(List<String> originais, PDType0Font fonte)
      throws IOException {
    var linhas = new ArrayList<String>();
    for (var original : originais)
      for (var parte : original.split("\\R", -1)) {
        var restante = parte.replaceAll("[\\p{Cntrl}]", " ");
        while (!restante.isEmpty()
            && fonte.getStringWidth(restante) / 1000 * TAMANHO_FONTE > LARGURA_UTIL) {
          float largura = 0;
          int corte = 0;
          while (corte < restante.length()) {
            int proximo = corte + Character.charCount(restante.codePointAt(corte));
            float medida =
                fonte.getStringWidth(restante.substring(corte, proximo)) / 1000 * TAMANHO_FONTE;
            if (largura + medida > LARGURA_UTIL) break;
            largura += medida;
            corte = proximo;
          }
          int espaco = restante.lastIndexOf(' ', corte);
          if (espaco > 0) corte = espaco;
          if (corte == 0) throw new IllegalStateException("Não foi possível ajustar texto ao PDF");
          linhas.add(restante.substring(0, corte));
          restante = restante.substring(corte).stripLeading();
        }
        linhas.add(restante);
      }
    return linhas;
  }

  private static byte[] pdf(DocumentoParaEmissao documento) {
    try (var doc = new PDDocument();
        var fonteDados =
            Objects.requireNonNull(
                PDDocument.class.getResourceAsStream(
                    "/org/apache/pdfbox/resources/ttf/LiberationSans-Regular.ttf"));
        var saida = new ByteArrayOutputStream()) {
      var fonte = PDType0Font.load(doc, fonteDados);
      doc.getDocumentInformation().setTitle("Cesbank - " + titulo(documento));
      doc.getDocumentInformation().setAuthor("Cesbank");
      var linhas = quebrar(texto(documento), fonte);
      for (int primeiro = 0; primeiro < linhas.size(); primeiro += LINHAS_POR_PAGINA) {
        var pagina = new PDPage(PDRectangle.A4);
        doc.addPage(pagina);
        try (var conteudo = new PDPageContentStream(doc, pagina)) {
          conteudo.beginText();
          conteudo.setFont(fonte, TAMANHO_FONTE);
          conteudo.setLeading(14);
          conteudo.newLineAtOffset(42, 800);
          conteudo.showText("CESBANK | " + titulo(documento));
          conteudo.newLine();
          conteudo.showText("Protocolo: " + documento.protocolo());
          conteudo.newLine();
          conteudo.showText("Página " + doc.getNumberOfPages());
          conteudo.newLine();
          conteudo.newLine();
          for (var linha :
              linhas.subList(primeiro, Math.min(primeiro + LINHAS_POR_PAGINA, linhas.size()))) {
            conteudo.showText(linha);
            conteudo.newLine();
          }
          conteudo.endText();
        }
      }
      doc.save(saida);
      return saida.toByteArray();
    } catch (IOException erro) {
      throw new IllegalStateException("Não foi possível gerar PDF", erro);
    }
  }
}
