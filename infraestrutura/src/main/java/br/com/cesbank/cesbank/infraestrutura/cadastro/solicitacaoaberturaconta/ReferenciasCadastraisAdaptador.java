package br.com.cesbank.cesbank.infraestrutura.cadastro.solicitacaoaberturaconta;

import br.com.cesbank.cesbank.aplicacao.cadastro.solicitacaoaberturaconta.spi.IInformacoesAberturaContaConsulta;
import br.com.cesbank.cesbank.dominio.cadastro.cliente.*;
import br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta.*;
import br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta.spi.IReferenciasCadastrais;
import br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.contabancaria.AberturaContaAdaptador;
import java.io.*;
import java.math.*;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.*;
import org.apache.commons.lang3.Validate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.json.BasicJsonParser;
import org.springframework.stereotype.Component;

@Component
public final class ReferenciasCadastraisAdaptador
    implements IReferenciasCadastrais, IInformacoesAberturaContaConsulta {
  private final ConsultaCepViaCep cep;
  private final Referencias referencias;
  private final Informacoes informacoes;
  private final List<Faixa> faixas;

  private record Faixa(Optional<BigDecimal> maxima, LimitesIniciais limites) {}

  @Autowired
  public ReferenciasCadastraisAdaptador(ConsultaCepViaCep cep) {
    this(
        cep,
        recurso("referencias-academicas.json"),
        recurso("termos-uso-academicos.md"),
        recurso("privacidade-academica.md"));
  }

  public ReferenciasCadastraisAdaptador(
      ConsultaCepViaCep cep, String json, String termos, String privacidade) {
    this.cep = Objects.requireNonNull(cep);
    try {
      var raiz = new BasicJsonParser().parseMap(Objects.requireNonNull(json));
      Set<String> documentos = new LinkedHashSet<>();
      for (var d : lista(raiz, "documentosObrigatorios"))
        documentos.add((String) Objects.requireNonNull(d));
      Set<Ocupacao> ocupacoes = new LinkedHashSet<>();
      for (var item : lista(raiz, "ocupacoes")) {
        var o = mapa(Objects.requireNonNull(item));
        ocupacoes.add(new Ocupacao(texto(o, "codigo"), texto(o, "descricao")));
      }
      referencias =
          new Referencias(
              documentos, ocupacoes, texto(raiz, "versaoTermos"), texto(raiz, "versaoPrivacidade"));
      Validate.isTrue(!ocupacoes.isEmpty(), "Ocupações não definidas");
      Set<SubtipoContaSolicitada> suportados = EnumSet.noneOf(SubtipoContaSolicitada.class);
      for (var subtipo : SubtipoContaSolicitada.values()) {
        try {
          AberturaContaAdaptador.exigirSubtipoSuportado(subtipo);
          suportados.add(subtipo);
        } catch (IllegalStateException indisponivel) {
          /* Capacidade explicitamente recusada pelo provedor de F2. */
        }
      }
      informacoes =
          new Informacoes(
              referencias.versaoTermos(),
              termos,
              referencias.versaoPrivacidade(),
              privacidade,
              suportados,
              "Contas conjuntas exigem cadastro aprovado e aceite autenticado de todos os"
                  + " titulares. Na simples, todos aprovam cada débito; na solidária, qualquer"
                  + " titular movimenta.");
      List<Faixa> lista = new ArrayList<>();
      for (var item : lista(raiz, "faixas")) {
        var f = mapa(Objects.requireNonNull(item));
        Validate.isTrue(f.containsKey("rendaMaxima"), "Faixa sem limite superior definido");
        lista.add(
            new Faixa(
                f.get("rendaMaxima") == null || "null".equals(f.get("rendaMaxima"))
                    ? Optional.empty()
                    : Optional.of(decimal(f, "rendaMaxima")),
                new LimitesIniciais(
                    decimal(f, "diario"),
                    decimal(f, "noturno"),
                    decimal(f, "porTransacao"),
                    decimal(f, "saque"))));
      }
      Validate.isTrue(!lista.isEmpty() && lista.getLast().maxima().isEmpty(), "Faixas incompletas");
      BigDecimal anterior = BigDecimal.valueOf(-1);
      for (int i = 0; i < lista.size() - 1; i++) {
        var max = lista.get(i).maxima().orElseThrow();
        Validate.isTrue(max.compareTo(anterior) > 0, "Faixas fora de ordem");
        anterior = max;
      }
      faixas = List.copyOf(lista);
    } catch (RuntimeException e) {
      throw new IllegalStateException("Integração pendente: referências cadastrais inválidas", e);
    }
  }

  private static Map<?, ?> mapa(Object valor) {
    if (valor instanceof String texto) return new BasicJsonParser().parseMap(texto);
    if (!(valor instanceof Map<?, ?> mapa))
      throw new IllegalArgumentException("Objeto JSON obrigatório");
    return mapa;
  }

  private static List<?> lista(Map<?, ?> n, String chave) {
    if (!(n.get(chave) instanceof List<?> lista))
      throw new IllegalArgumentException("Lista JSON obrigatória: " + chave);
    return lista;
  }

  private static String texto(Map<?, ?> n, String chave) {
    if (!(n.get(chave) instanceof String valor))
      throw new IllegalArgumentException("Texto JSON obrigatório: " + chave);
    return valor;
  }

  private static BigDecimal decimal(Map<?, ?> n, String campo) {
    return new BigDecimal(texto(n, campo));
  }

  private static String recurso(String nome) {
    try (var entrada =
        ReferenciasCadastraisAdaptador.class.getResourceAsStream("/cadastro/" + nome)) {
      if (entrada == null)
        throw new IllegalStateException("Integração pendente: referências cadastrais ausentes");
      return new String(entrada.readAllBytes(), StandardCharsets.UTF_8);
    } catch (IOException e) {
      throw new IllegalStateException(
          "Integração pendente: referências cadastrais indisponíveis", e);
    }
  }

  public Referencias vigentes() {
    return referencias;
  }

  public Informacoes informacoes() {
    return informacoes;
  }

  private static String normalizar(String texto) {
    return Normalizer.normalize(Validate.notBlank(texto).trim(), Normalizer.Form.NFD)
        .replaceAll("\\p{M}", "")
        .toUpperCase(Locale.ROOT);
  }

  public String codigoIbgePara(String codigoCep, String municipio, String uf) {
    var endereco = cep.consultar(codigoCep);
    Validate.isTrue(
        normalizar(endereco.municipio()).equals(normalizar(municipio)) && endereco.uf().equals(uf),
        "Município ou UF incompatível com o CEP");
    return endereco.ibge();
  }

  public boolean enderecoCompativel(Endereco endereco) {
    Objects.requireNonNull(endereco);
    var dados = cep.consultar(endereco.cep());
    return normalizar(dados.municipio()).equals(normalizar(endereco.municipio()))
        && dados.uf().equals(endereco.uf())
        && dados.ibge().equals(endereco.codigoIbge());
  }

  public LimitesIniciais limitesPara(QualificacaoCliente qualificacao) {
    Objects.requireNonNull(qualificacao);
    Validate.isTrue(
        referencias.ocupacoes().stream().anyMatch(o -> o.codigo().equals(qualificacao.ocupacao())),
        "Ocupação inválida");
    if (qualificacao.renda().periodicidade().equals("OUTROS"))
      return new LimitesIniciais(
          BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
    var mensal = qualificacao.renda().mensalizada();
    return faixas.stream()
        .filter(f -> f.maxima().isEmpty() || mensal.compareTo(f.maxima().orElseThrow()) <= 0)
        .findFirst()
        .orElseThrow()
        .limites();
  }
}
