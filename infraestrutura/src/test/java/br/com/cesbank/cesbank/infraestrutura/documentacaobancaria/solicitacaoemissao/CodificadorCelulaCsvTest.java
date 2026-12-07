package br.com.cesbank.cesbank.infraestrutura.documentacaobancaria.solicitacaoemissao;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;

class CodificadorCelulaCsvTest {
  static Stream<Arguments> celulas() {
    return Stream.of(
        Arguments.of("", "\"\""),
        Arguments.of("João; \"Pix\"\nlinha", "\"João; \"\"Pix\"\"\nlinha\""),
        Arguments.of("100.50", "\"100.50\""),
        Arguments.of("  texto", "\"  texto\""),
        Arguments.of(" \t", "\" \t\""),
        Arguments.of("=1+1", "\"'=1+1\""),
        Arguments.of("+1", "\"'+1\""),
        Arguments.of("-1", "\"'-1\""),
        Arguments.of("@SOMA(A1)", "\"'@SOMA(A1)\""),
        Arguments.of("  =1+1", "\"'  =1+1\""),
        Arguments.of("\ttexto", "\"'\ttexto\""),
        Arguments.of("\rtexto", "\"'\rtexto\""),
        Arguments.of("'=1+1", "\"'=1+1\""));
  }

  @ParameterizedTest
  @MethodSource("celulas")
  void composicaoSeguraPreservaCodificacaoAtual(String texto, String esperado) {
    ICodificadorCelulaCsv codificador =
        new CodificadorCelulaCsvSeguro(new CodificadorCelulaCsv());
    assertEquals(esperado, codificador.codificar(texto));
  }

  @Test
  void componenteConcretoSomenteEscapaCsv() {
    assertEquals("\"=\"\"Pix\"\";\n\"", new CodificadorCelulaCsv().codificar("=\"Pix\";\n"));
  }

  @Test
  void decoradorBaseDelegaUmaVezERetornaResultadoDoEnvolvido() {
    var envolvido = mock(ICodificadorCelulaCsv.class);
    when(envolvido.codificar("texto")).thenReturn("resultado");
    ICodificadorCelulaCsv decorador = new CodificadorCelulaCsvDecorador(envolvido) {};
    assertEquals("resultado", decorador.codificar("texto"));
    verify(envolvido).codificar("texto");
    verifyNoMoreInteractions(envolvido);
  }

  @Test
  void protegeAntesDeDelegarUmaUnicaVezSemCodificarNovamente() {
    var envolvido = mock(ICodificadorCelulaCsv.class);
    when(envolvido.codificar("'=\"Pix\"")).thenReturn("resultado");
    ICodificadorCelulaCsv decorador = new CodificadorCelulaCsvSeguro(envolvido);
    assertEquals("resultado", decorador.codificar("=\"Pix\""));
    verify(envolvido).codificar("'=\"Pix\"");
    verifyNoMoreInteractions(envolvido);
  }

  @Test
  void decoradoresPodemSerEncadeadosSemDuplicarProtecaoOuAspas() {
    ICodificadorCelulaCsv codificador =
        new CodificadorCelulaCsvSeguro(
            new CodificadorCelulaCsvSeguro(new CodificadorCelulaCsv()));
    assertEquals("\"'=1+1\"", codificador.codificar("=1+1"));
  }

  @Test
  void propagaFalhaDoComponenteSemOcultaLa() {
    var envolvido = mock(ICodificadorCelulaCsv.class);
    var falha = new IllegalStateException("Falha de codificação");
    when(envolvido.codificar("texto")).thenThrow(falha);
    assertSame(
        falha,
        assertThrows(
            IllegalStateException.class,
            () -> new CodificadorCelulaCsvSeguro(envolvido).codificar("texto")));
  }

  @Test
  void rejeitaComponentesETextosNulosAntesDeDelegar() {
    assertThrows(NullPointerException.class, () -> new CodificadorCelulaCsvSeguro(null));
    assertThrows(NullPointerException.class, () -> new CodificadorCelulaCsv().codificar(null));
    assertThrows(NullPointerException.class, () -> new EmissorArquivo(null));
    var envolvido = mock(ICodificadorCelulaCsv.class);
    assertThrows(
        NullPointerException.class, () -> new CodificadorCelulaCsvSeguro(envolvido).codificar(null));
    assertThrows(
        NullPointerException.class,
        () -> new CodificadorCelulaCsvDecorador(envolvido) {}.codificar(null));
    verifyNoInteractions(envolvido);
  }
}
