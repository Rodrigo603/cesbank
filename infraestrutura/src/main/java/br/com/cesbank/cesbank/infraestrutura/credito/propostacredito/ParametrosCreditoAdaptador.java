package br.com.cesbank.cesbank.infraestrutura.credito.propostacredito;

import br.com.cesbank.cesbank.dominio.credito.propostacredito.*;
import br.com.cesbank.cesbank.dominio.credito.propostacredito.spi.IParametrosCredito;
import java.io.*;
import java.math.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.apache.commons.lang3.Validate;
import org.springframework.boot.json.BasicJsonParser;
import org.springframework.stereotype.Component;

@Component
public final class ParametrosCreditoAdaptador implements IParametrosCredito {
  private final PoliticaCredito politica;
  private final CriteriosAnaliseCredito criterios;

  public ParametrosCreditoAdaptador() {
    this(recurso());
  }

  public ParametrosCreditoAdaptador(String texto) {
    try {
      var p = new BasicJsonParser().parseMap(Objects.requireNonNull(texto));
      Validate.notBlank(texto(p, "versao"));
      politica =
          new PoliticaCredito(
              d(p, "valorMinimo"),
              d(p, "valorMaximo"),
              inteiro(p, "mesesMinimos"),
              inteiro(p, "mesesMaximos"),
              d(p, "jurosMensais"),
              d(p, "comprometimentoMaximo"),
              inteiro(p, "validadeMinutos"),
              inteiro(p, "carenciaDias"),
              d(p, "tarifa"),
              d(p, "aliquotaFixa"),
              d(p, "aliquotaDiaria"),
              inteiro(p, "tetoDiasTributo"),
              d(p, "multa"),
              d(p, "moraMensal"));
      criterios = new CriteriosAnaliseCredito(inteiro(p, "mesesHistorico"));
    } catch (RuntimeException e) {
      throw new IllegalStateException("Integração pendente: política de crédito inválida", e);
    }
  }

  private static BigDecimal d(Map<?, ?> n, String chave) {
    return new BigDecimal(texto(n, chave));
  }

  private static String texto(Map<?, ?> n, String chave) {
    if (!(n.get(chave) instanceof String valor))
      throw new IllegalArgumentException("Texto JSON obrigatório: " + chave);
    return valor;
  }

  private static int inteiro(Map<?, ?> n, String chave) {
    return Math.toIntExact(Long.parseLong(Objects.requireNonNull(n.get(chave), chave).toString()));
  }

  private static String recurso() {
    try (var entrada =
        ParametrosCreditoAdaptador.class.getResourceAsStream("/credito/politica-academica.json")) {
      if (entrada == null)
        throw new IllegalStateException("Integração pendente: política de crédito ausente");
      return new String(entrada.readAllBytes(), StandardCharsets.UTF_8);
    } catch (IOException e) {
      throw new IllegalStateException("Integração pendente: política de crédito indisponível", e);
    }
  }

  public PoliticaCredito vigente(String cliente) {
    Validate.notBlank(cliente, "Cliente obrigatório");
    return politica;
  }

  public CriteriosAnaliseCredito criterios() {
    return criterios;
  }
}
