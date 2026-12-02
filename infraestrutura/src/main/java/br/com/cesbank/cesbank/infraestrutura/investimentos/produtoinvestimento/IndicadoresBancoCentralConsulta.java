package br.com.cesbank.cesbank.infraestrutura.investimentos.produtoinvestimento;

import br.com.cesbank.cesbank.aplicacao.investimentos.aplicacao.PainelMercado;
import br.com.cesbank.cesbank.aplicacao.investimentos.aplicacao.spi.IIndicadoresMercadoConsulta;
import br.com.cesbank.cesbank.dominio.investimentos.produtoinvestimento.spi.IIndicadoresConsulta;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Function;
import java.util.regex.Pattern;
import org.slf4j.*;
import org.springframework.stereotype.Component;

@Component
public class IndicadoresBancoCentralConsulta
    implements IIndicadoresConsulta, IIndicadoresMercadoConsulta {
  public static final String SERIE_CDI_ANUAL = "4389";
  public static final String SERIE_IPCA_12_MESES = "13522";
  public static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");
  private static final Logger LOG = LoggerFactory.getLogger(IndicadoresBancoCentralConsulta.class);
  private static final String ENDERECO =
      "https://api.bcb.gov.br/dados/serie/bcdata.sgs.%s/dados?formato=json&dataInicial=%s&dataFinal=%s";
  private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
  private static final Pattern ITEM =
      Pattern.compile(
          "\\{\\s*\"data\"\\s*:\\s*\"(\\d{2}/\\d{2}/\\d{4})\"\\s*,\\s*\"valor\"\\s*:\\s*\"(-?[0-9.]+)\"\\s*\\}");
  private static final Duration VALIDADE_ANO_CORRENTE = Duration.ofHours(6);
  private static final Duration ESPERA_APOS_FALHA = Duration.ofMinutes(5);
  private static final int DIAS_ANTES_DO_ANO = 60;

  private final IIndicadoresConsulta reserva = new IndicadoresFixosConsulta();
  private final HttpClient http =
      HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
  private final Map<String, NavigableMap<LocalDate, BigDecimal>> valores = new HashMap<>();
  private final Map<String, Instant> carregadoEm = new HashMap<>();
  private final Map<String, Instant> falhouEm = new HashMap<>();

  @Override
  public BigDecimal cdiAnual(LocalDate dia) {
    return valor(SERIE_CDI_ANUAL, dia, reserva::cdiAnual);
  }

  @Override
  public BigDecimal ipcaAnual(LocalDate dia) {
    return valor(SERIE_IPCA_12_MESES, dia, reserva::ipcaAnual);
  }

  @Override
  public synchronized List<PainelMercado.Indicador> vigentes(LocalDate hoje) {
    Objects.requireNonNull(hoje);
    return List.of(
        indicador("CDI", "% a.a.", SERIE_CDI_ANUAL, hoje, reserva.cdiAnual(hoje)),
        indicador("IPCA (12 meses)", "%", SERIE_IPCA_12_MESES, hoje, reserva.ipcaAnual(hoje)));
  }

  private PainelMercado.Indicador indicador(
      String nome, String unidade, String serie, LocalDate hoje, BigDecimal alternativa) {
    garantirAno(serie, hoje.getYear());
    var entrada =
        valores.getOrDefault(serie, Collections.emptyNavigableMap()).floorEntry(hoje);
    if (entrada == null)
      return new PainelMercado.Indicador(
          nome, alternativa.toPlainString(), unidade, hoje.toString(), "Reserva (valor fixo)");
    return new PainelMercado.Indicador(
        nome,
        entrada.getValue().toPlainString(),
        unidade,
        entrada.getKey().toString(),
        "Banco Central · SGS " + serie);
  }

  private synchronized BigDecimal valor(
      String serie, LocalDate dia, Function<LocalDate, BigDecimal> alternativa) {
    Objects.requireNonNull(dia);
    garantirAno(serie, dia.getYear());
    var serieCarregada = valores.getOrDefault(serie, Collections.emptyNavigableMap());
    var entrada = serieCarregada.floorEntry(dia);
    if (entrada != null) return entrada.getValue();
    LOG.warn("Série {} do Banco Central sem valor até {}; usando valor fixo", serie, dia);
    return alternativa.apply(dia);
  }

  private void garantirAno(String serie, int ano) {
    var chave = serie + ":" + ano;
    var agora = Instant.now();
    var hoje = LocalDate.now(FUSO);
    var carregado = carregadoEm.get(chave);
    boolean anoCorrente = ano >= hoje.getYear();
    if (carregado != null
        && (!anoCorrente || carregado.plus(VALIDADE_ANO_CORRENTE).isAfter(agora))) return;
    var falha = falhouEm.get(chave);
    if (falha != null && falha.plus(ESPERA_APOS_FALHA).isAfter(agora)) return;
    var inicio = LocalDate.of(ano, 1, 1).minusDays(DIAS_ANTES_DO_ANO);
    var fim = LocalDate.of(ano, 12, 31);
    if (fim.isAfter(hoje)) fim = hoje;
    if (inicio.isAfter(fim)) inicio = fim.minusDays(DIAS_ANTES_DO_ANO);
    var uri = URI.create(ENDERECO.formatted(serie, DATA.format(inicio), DATA.format(fim)));
    var corpo = buscar(uri);
    if (corpo.isEmpty()) {
      falhouEm.put(chave, agora);
      LOG.warn("Banco Central indisponível para a série {} em {}; usando valor fixo", serie, ano);
      return;
    }
    var destino = valores.computeIfAbsent(serie, s -> new TreeMap<>());
    var item = ITEM.matcher(corpo.orElseThrow());
    while (item.find())
      destino.put(LocalDate.parse(item.group(1), DATA), new BigDecimal(item.group(2)));
    carregadoEm.put(chave, agora);
    falhouEm.remove(chave);
  }

  protected Optional<String> buscar(URI uri) {
    try {
      var resposta =
          http.send(
              HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(15)).GET().build(),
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
