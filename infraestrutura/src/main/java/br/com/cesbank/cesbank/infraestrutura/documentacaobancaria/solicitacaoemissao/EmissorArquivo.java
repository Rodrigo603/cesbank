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
  private static final DateTimeFormatter HORARIO =
      DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss").withZone(PeriodoExtrato.FUSO);

  @Override
  public ArquivoGerado gerar(DocumentoParaEmissao dados, FormatoArquivo formato) {
    Objects.requireNonNull(dados);
    Objects.requireNonNull(formato);
    return ArquivoGerado.novo(formato, formato == FormatoArquivo.CSV ? csv(dados) : pdf(dados));
  }

  private static String titulo(DocumentoParaEmissao d) {
    return d.tipo() == TipoEmissao.EXTRATO ? "EXTRATO" : "SEGUNDA VIA DE COMPROVANTE";
  }

  private static String tipos(DocumentoParaEmissao d) {
    return d.filtro()
        .map(f -> f.tipos().isEmpty() ? "Todos" : String.join(", ", new TreeSet<>(f.tipos())))
        .orElse("Operação original");
  }

  private static String natureza(DocumentoParaEmissao d) {
    return d.tipo() == TipoEmissao.SEGUNDA_VIA
        ? d.lancamentos().getFirst().natureza().name()
        : d.filtro().flatMap(FiltroExtrato::natureza).map(Enum::name).orElse("Todas");
  }

  private static String inicio(DocumentoParaEmissao d) {
    return d.filtro()
        .map(f -> f.periodo().inicio().toString())
        .orElseGet(
            () ->
                d.lancamentos()
                    .getFirst()
                    .instante()
                    .atZone(PeriodoExtrato.FUSO)
                    .toLocalDate()
                    .toString());
  }

  private static String fim(DocumentoParaEmissao d) {
    return d.filtro().map(f -> f.periodo().fim().toString()).orElseGet(() -> inicio(d));
  }

  private static byte[] csv(DocumentoParaEmissao d) {
    var linhas = new ArrayList<List<String>>();
    linhas.add(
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
            "Autenticação original"));
    var meta =
        List.of(
            d.protocolo(),
            titulo(d),
            HORARIO.format(d.emitidoEm()),
            d.conta().numero(),
            d.conta().agencia(),
            d.conta().titular(),
            inicio(d),
            fim(d),
            tipos(d),
            natureza(d),
            Integer.toString(d.lancamentos().size()));
    for (var l : d.lancamentos()) {
      var row = new ArrayList<>(meta);
      row.addAll(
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
      linhas.add(row);
    }
    if (d.lancamentos().isEmpty()) {
      var vazia = new ArrayList<>(meta);
      while (vazia.size() < 22) vazia.add("");
      linhas.add(vazia);
    }
    var resultado = new StringBuilder("\uFEFF");
    for (var linha : linhas)
      resultado
          .append(
              linha.stream()
                  .map(EmissorArquivo::celula)
                  .collect(java.util.stream.Collectors.joining(";")))
          .append("\r\n");
    return resultado.toString().getBytes(StandardCharsets.UTF_8);
  }

  private static String celula(String texto) {
    var inicio = Objects.requireNonNull(texto).stripLeading();
    // Todos os campos numéricos gerados são não negativos; entradas textuais não viram fórmulas.
    if (!inicio.isEmpty() && "=+-@".indexOf(inicio.charAt(0)) >= 0
        || texto.startsWith("\t")
        || texto.startsWith("\r")) texto = "'" + texto;
    return "\"" + texto.replace("\"", "\"\"") + "\"";
  }

  private static List<String> texto(DocumentoParaEmissao d) {
    var r = new ArrayList<String>();
    r.add("Emitido em: " + HORARIO.format(d.emitidoEm()));
    r.add("Titular: " + d.conta().titular());
    r.add("Agência: " + d.conta().agencia() + " | Conta própria: " + d.conta().numero());
    var dataBr = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    r.add(
        "Período: "
            + java.time.LocalDate.parse(inicio(d)).format(dataBr)
            + " a "
            + java.time.LocalDate.parse(fim(d)).format(dataBr));
    r.add("Tipos: " + tipos(d) + " | Natureza: " + natureza(d));
    r.add("Total de lançamentos: " + d.lancamentos().size());
    r.add("");
    for (var l : d.lancamentos()) {
      r.add(
          HORARIO.format(l.instante())
              + " | "
              + l.tipo()
              + " | "
              + l.natureza()
              + " | R$ "
              + l.valor().toPlainString().replace('.', ','));
      r.add("Transação: " + l.identificador() + " | Situação: " + l.situacao());
      r.add("Descrição: " + l.descricao());
      l.contraparte()
          .ifPresent(
              c ->
                  r.add(
                      "Contraparte: "
                          + c.nome()
                          + " | Documento: "
                          + c.documento()
                          + " | Conta: "
                          + c.conta()));
      l.autenticacao().ifPresent(a -> r.add("Autenticação original: " + a));
      r.add("");
    }
    if (d.lancamentos().isEmpty()) r.add("Nenhum lançamento para os filtros informados.");
    return r;
  }

  private static List<String> quebrar(List<String> originais, PDType0Font fonte)
      throws IOException {
    var linhas = new ArrayList<String>();
    for (var original : originais)
      for (var parte : original.split("\\R", -1)) {
        var restante = parte.replaceAll("[\\p{Cntrl}]", " ");
        while (!restante.isEmpty() && fonte.getStringWidth(restante) / 1000 * 10 > 510) {
          float largura = 0;
          int corte = 0;
          while (corte < restante.length()) {
            int proximo = corte + Character.charCount(restante.codePointAt(corte));
            float medida = fonte.getStringWidth(restante.substring(corte, proximo)) / 1000 * 10;
            if (largura + medida > 510) break;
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

  private static byte[] pdf(DocumentoParaEmissao d) {
    try (var doc = new PDDocument();
        var fonteDados =
            Objects.requireNonNull(
                PDDocument.class.getResourceAsStream(
                    "/org/apache/pdfbox/resources/ttf/LiberationSans-Regular.ttf"));
        var saida = new ByteArrayOutputStream()) {
      var fonte = PDType0Font.load(doc, fonteDados);
      doc.getDocumentInformation().setTitle("Cesbank - " + titulo(d));
      doc.getDocumentInformation().setAuthor("Cesbank");
      var linhas = quebrar(texto(d), fonte);
      for (int primeiro = 0; primeiro < linhas.size(); primeiro += 48) {
        var pagina = new PDPage(PDRectangle.A4);
        doc.addPage(pagina);
        try (var conteudo = new PDPageContentStream(doc, pagina)) {
          conteudo.beginText();
          conteudo.setFont(fonte, 10);
          conteudo.setLeading(14);
          conteudo.newLineAtOffset(42, 800);
          conteudo.showText("CESBANK | " + titulo(d));
          conteudo.newLine();
          conteudo.showText("Protocolo: " + d.protocolo());
          conteudo.newLine();
          conteudo.showText("Página " + doc.getNumberOfPages());
          conteudo.newLine();
          conteudo.newLine();
          for (var linha : linhas.subList(primeiro, Math.min(primeiro + 48, linhas.size()))) {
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
