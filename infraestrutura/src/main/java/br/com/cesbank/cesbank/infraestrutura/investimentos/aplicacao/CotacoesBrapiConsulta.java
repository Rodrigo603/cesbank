package br.com.cesbank.cesbank.infraestrutura.investimentos.aplicacao;

import br.com.cesbank.cesbank.aplicacao.investimentos.aplicacao.PainelMercado;
import br.com.cesbank.cesbank.aplicacao.investimentos.aplicacao.spi.ICotacoesMercadoConsulta;
import br.com.cesbank.cesbank.dominio.investimentos.aplicacao.spi.ICotacaoConsulta;
import br.com.cesbank.cesbank.dominio.investimentos.produtoinvestimento.ProdutoInvestimento;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.Dinheiro;
import java.math.*;
import java.net.URI;
import java.net.http.*;
import java.time.*;
import java.util.*;
import java.util.regex.Pattern;
import org.apache.commons.lang3.Validate;
import org.slf4j.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class CotacoesBrapiConsulta implements ICotacaoConsulta, ICotacoesMercadoConsulta {
  private static final Logger LOG = LoggerFactory.getLogger(CotacoesBrapiConsulta.class);
  private static final String ENDERECO = "https://brapi.dev/api/quote/%s";
  private static final String NUMERO = "(-?[0-9]+(?:\\.[0-9]+)?(?:[eE][-+]?[0-9]+)?)";
  private static final Pattern PRECO = Pattern.compile("\"regularMarketPrice\"\\s*:\\s*" + NUMERO);
  private static final Pattern VARIACAO =
      Pattern.compile("\"regularMarketChangePercent\"\\s*:\\s*" + NUMERO);
  private static final Pattern HORARIO =
      Pattern.compile("\"regularMarketTime\"\\s*:\\s*\"([^\"]+)\"");
  private static final Duration VALIDADE = Duration.ofSeconds(60);
  private static final String FONTE = "brapi.dev";

  private record Leitura(Dinheiro preco, BigDecimal variacao, Instant mercadoEm, Instant em) {}

  private final String token;
  private final Dinheiro corretagem;
  private final ICotacaoConsulta reserva = new CotacoesFixasConsulta();
  private final HttpClient http =
      HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
  private final Map<String, Leitura> ultimas = new HashMap<>();

  public CotacoesBrapiConsulta(
      @Value("${cesbank.brapi.token:${BRAPI_TOKEN:}}") String token,
      @Value("${cesbank.investimentos.corretagem:4.90}") String corretagem) {
    this.token = Objects.requireNonNull(token).trim();
    this.corretagem = Dinheiro.reais(corretagem);
    if (this.token.isEmpty())
      LOG.warn("BRAPI_TOKEN não configurado; cotações usarão valores fixos de reserva");
  }

  @Override
  public Dinheiro cotacao(String codigoNegociacao) {
    return leitura(codigoNegociacao)
        .map(Leitura::preco)
        .orElseGet(() -> reserva.cotacao(codigoNegociacao));
  }

  @Override
  public PainelMercado.Cotacao detalhar(String codigoNegociacao) {
    var leitura = leitura(codigoNegociacao);
    if (leitura.isPresent()) {
      var l = leitura.orElseThrow();
      return new PainelMercado.Cotacao(
          codigoNegociacao,
          l.preco().formatado(),
          l.variacao().setScale(2, RoundingMode.HALF_EVEN).toPlainString(),
          l.mercadoEm().toString(),
          FONTE,
          false);
    }
    return new PainelMercado.Cotacao(
        codigoNegociacao,
        reserva.cotacao(codigoNegociacao).formatado(),
        "0.00",
        Instant.now().toString(),
        "Reserva (valor fixo)",
        true);
  }

  @Override
  public Dinheiro corretagem() {
    return corretagem;
  }

  private synchronized Optional<Leitura> leitura(String codigoNegociacao) {
    Validate.matchesPattern(
        Objects.requireNonNull(codigoNegociacao),
        ProdutoInvestimento.FORMATO_CODIGO,
        "Código de negociação inválido: %s",
        codigoNegociacao);
    var agora = Instant.now();
    var ultima = ultimas.get(codigoNegociacao);
    if (ultima != null && ultima.em().plus(VALIDADE).isAfter(agora)) return Optional.of(ultima);
    if (!token.isEmpty()) {
      var nova =
          buscar(URI.create(ENDERECO.formatted(codigoNegociacao))).flatMap(c -> ler(c, agora));
      if (nova.isPresent()) {
        ultimas.put(codigoNegociacao, nova.orElseThrow());
        return nova;
      }
      LOG.warn("brapi indisponível para {}; usando a última cotação conhecida", codigoNegociacao);
    }
    return Optional.ofNullable(ultima);
  }

  private Optional<Leitura> ler(String corpo, Instant agora) {
    var preco = PRECO.matcher(corpo);
    if (!preco.find()) return Optional.empty();
    var valor =
        new BigDecimal(preco.group(1)).setScale(Dinheiro.CASAS_DECIMAIS, RoundingMode.HALF_EVEN);
    if (valor.signum() <= 0) return Optional.empty();
    var variacao = VARIACAO.matcher(corpo);
    var horario = HORARIO.matcher(corpo);
    Instant mercadoEm = agora;
    if (horario.find()) {
      try {
        mercadoEm = Instant.parse(horario.group(1));
      } catch (java.time.format.DateTimeParseException erro) {
        mercadoEm = agora;
      }
    }
    return Optional.of(
        new Leitura(
            new Dinheiro(valor, Dinheiro.REAL),
            variacao.find() ? new BigDecimal(variacao.group(1)) : BigDecimal.ZERO,
            mercadoEm,
            agora));
  }

  protected Optional<String> buscar(URI uri) {
    try {
      var resposta =
          http.send(
              HttpRequest.newBuilder(uri)
                  .timeout(Duration.ofSeconds(15))
                  .header("Authorization", "Bearer " + token)
                  .GET()
                  .build(),
              HttpResponse.BodyHandlers.ofString());
      return resposta.statusCode() == 200 ? Optional.of(resposta.body()) : Optional.empty();
    } catch (java.io.IOException erro) {
      return Optional.empty();
    } catch (InterruptedException erro) {
      Thread.currentThread().interrupt();
      return Optional.empty();
    }
  }
}
