package br.com.cesbank.cesbank.infraestrutura.cadastro.solicitacaoaberturaconta;

import static org.junit.jupiter.api.Assertions.*;

import com.sun.net.httpserver.HttpServer;
import java.net.*;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class ConsultaCepViaCepTest {
  @Test
  void consultaDadosReaisDoContratoSemFixarIbge() throws Exception {
    var servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    servidor.createContext(
        "/50000000/json/",
        e -> {
          byte[] corpo =
              "{\"localidade\":\"Recife\",\"uf\":\"PE\",\"ibge\":\"2611606\"}"
                  .getBytes(StandardCharsets.UTF_8);
          e.sendResponseHeaders(200, corpo.length);
          e.getResponseBody().write(corpo);
          e.close();
        });
    servidor.createContext(
        "/99999999/json/",
        e -> {
          byte[] b = "{\"erro\":true}".getBytes();
          e.sendResponseHeaders(200, b.length);
          e.getResponseBody().write(b);
          e.close();
        });
    servidor.start();
    try (var cliente = HttpClient.newHttpClient()) {
      var consulta =
          new ConsultaCepViaCep(
              cliente, URI.create("http://127.0.0.1:" + servidor.getAddress().getPort() + "/"));
      assertEquals("2611606", consulta.consultar("50000000").ibge());
      assertEquals("Recife", consulta.consultar("50000000").municipio());
      assertThrows(IllegalArgumentException.class, () -> consulta.consultar("99999999"));
      assertThrows(IllegalArgumentException.class, () -> consulta.consultar("abc"));
    } finally {
      servidor.stop(0);
    }
  }

  @Test
  void falhaHttpNaoViraEnderecoAprovado() throws Exception {
    var servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    servidor.createContext(
        "/",
        e -> {
          e.sendResponseHeaders(503, -1);
          e.close();
        });
    servidor.start();
    try (var cliente = HttpClient.newHttpClient()) {
      var consulta =
          new ConsultaCepViaCep(
              cliente, URI.create("http://127.0.0.1:" + servidor.getAddress().getPort() + "/"));
      assertThrows(IllegalStateException.class, () -> consulta.consultar("50000000"));
    } finally {
      servidor.stop(0);
    }
  }
}
