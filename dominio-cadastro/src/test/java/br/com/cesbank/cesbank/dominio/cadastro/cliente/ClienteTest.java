package br.com.cesbank.cesbank.dominio.cadastro.cliente;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

public class ClienteTest {
  @Test
  void rejeitaCpfComVerificadorIncorreto() {
    assertThrows(IllegalArgumentException.class, () -> new Cpf("12345678900"));
  }

  @Test
  void rejeitaCpfComDigitosRepetidos() {
    assertThrows(IllegalArgumentException.class, () -> new Cpf("11111111111"));
  }

  @Test
  void aceitaCpfComVerificadoresValidos() {
    assertEquals("52998224725", new Cpf("52998224725").toString());
  }
}
