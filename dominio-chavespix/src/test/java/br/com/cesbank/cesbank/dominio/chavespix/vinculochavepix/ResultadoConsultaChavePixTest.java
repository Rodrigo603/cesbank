package br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class ResultadoConsultaChavePixTest {
  @Test
  void mascaraNomeEDocumentoSemIncluirNumeroDaConta() {
    var resultado =
        ResultadoConsultaChavePix.mascarar(
            new DadosChaveDict(
                "Maria Souza de Oliveira", "12345678901", "Cesbank (12345678)", "CONTA_CORRENTE", "12345-6"));
    assertEquals("Maria S. D. O.", resultado.nomeMascarado());
    assertEquals("*********01", resultado.documentoMascarado());
    assertFalse(resultado.toString().contains("12345-6"));
  }
}