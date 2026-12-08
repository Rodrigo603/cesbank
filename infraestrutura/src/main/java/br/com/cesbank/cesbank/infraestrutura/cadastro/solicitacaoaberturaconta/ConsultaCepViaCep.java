package br.com.cesbank.cesbank.infraestrutura.cadastro.solicitacaoaberturaconta;

import java.io.*;
import java.net.*;
import java.net.http.*;
import java.time.Duration;
import java.util.*;
import org.apache.commons.lang3.Validate;
import org.springframework.boot.json.BasicJsonParser;
import org.springframework.stereotype.Component;

@Component
public final class ConsultaCepViaCep {
  public record EnderecoCep(String municipio, String uf, String ibge) {
    public EnderecoCep {
      Validate.notBlank(municipio);
      Validate.matchesPattern(uf, "[A-Z]{2}");
      Validate.matchesPattern(ibge, "[0-9]{7}");
    }
  }

  private final HttpClient cliente;
  private final URI base;

  public ConsultaCepViaCep() {
    this(
        HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build(),
        URI.create("https://viacep.com.br/ws/"));
  }

  public ConsultaCepViaCep(HttpClient cliente, URI base) {
    this.cliente = Objects.requireNonNull(cliente);
    this.base = Objects.requireNonNull(base);
    Validate.isTrue(
        Set.of("http", "https").contains(base.getScheme()), "Endereço de serviço inválido");
  }

  public EnderecoCep consultar(String cep) {
    Validate.matchesPattern(Objects.requireNonNull(cep), "[0-9]{8}", "CEP inválido");
    try {
      var pedido =
          HttpRequest.newBuilder(base.resolve(cep + "/json/"))
              .timeout(Duration.ofSeconds(5))
              .GET()
              .build();
      var resposta = cliente.send(pedido, HttpResponse.BodyHandlers.ofString());
      if (resposta.statusCode() != 200)
        throw new IllegalStateException("Integração pendente: consulta CEP indisponível");
      var json = new BasicJsonParser().parseMap(resposta.body());
      if (Boolean.TRUE.equals(json.get("erro")) || "true".equals(json.get("erro")))
        throw new IllegalArgumentException("CEP não encontrado");
      try {
        return new EnderecoCep(
            Objects.toString(json.get("localidade"), ""),
            Objects.toString(json.get("uf"), ""),
            Objects.toString(json.get("ibge"), ""));
      } catch (IllegalArgumentException e) {
        throw new IllegalStateException("Integração pendente: resposta de CEP inválida", e);
      }
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new IllegalStateException("Integração pendente: consulta CEP interrompida", e);
    } catch (IOException | org.springframework.boot.json.JsonParseException e) {
      throw new IllegalStateException("Integração pendente: consulta CEP indisponível", e);
    }
  }
}
