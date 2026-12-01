package br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix;

import static org.junit.jupiter.api.Assertions.*;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class ChavePixTest {
  @Test
  void normalizaEmailAntesDeValidarEExigeFormatoCanonico() {
    var email = new ChavePix(TipoChavePix.EMAIL, "Financeiro@Cesbank.com");
    assertEquals("financeiro@cesbank.com", email.valor());
    assertThrows(
        IllegalArgumentException.class,
        () -> new ChavePix(TipoChavePix.EMAIL, "cliente com espaço@cesbank.com"));
    assertThrows(
        IllegalArgumentException.class,
        () ->
            new ChavePix(
                TipoChavePix.EMAIL,
                "abcdefghijklmnopqrstuvwxyzabcdefghijklmnopqrstuvwxyzabcdefghijklmnopqrstuvwxy@a.com"));
  }

  @Test
  void validaCpfComDigitosVerificadoresERejeitaSequenciaRepetida() {
    assertEquals("52998224725", new ChavePix(TipoChavePix.CPF, "52998224725").valor());
    assertThrows(
        IllegalArgumentException.class,
        () -> new ChavePix(TipoChavePix.CPF, "52998224724"));
    assertThrows(
        IllegalArgumentException.class,
        () -> new ChavePix(TipoChavePix.CPF, "11111111111"));
  }

  @Test
  void validaCnpjNumericoEAlfanumericoPelosPesosFornecidos() {
    assertEquals("00000000000191", new ChavePix(TipoChavePix.CNPJ, "00000000000191").valor());
    assertEquals("AB12CD34EF5602", new ChavePix(TipoChavePix.CNPJ, "AB12CD34EF5602").valor());
    assertEquals(17, ChavePix.valorAlfanumerico('A'));
    assertEquals(42, ChavePix.valorAlfanumerico('Z'));
    assertThrows(
        IllegalArgumentException.class,
        () -> new ChavePix(TipoChavePix.CNPJ, "00000000000192"));
    assertThrows(
        IllegalArgumentException.class,
        () -> new ChavePix(TipoChavePix.CNPJ, "ab12cd34ef5602"));
  }

  @Test
  void validaTelefoneE164EChaveAleatoriaV4() {
    assertEquals("+5581999998888", new ChavePix(TipoChavePix.TELEFONE, "+5581999998888").valor());
    assertThrows(
        IllegalArgumentException.class,
        () -> new ChavePix(TipoChavePix.TELEFONE, "81999998888"));
    var chave = ChavePix.aleatoria();
    assertEquals(TipoChavePix.ALEATORIA, chave.tipo());
    assertEquals(4, UUID.fromString(chave.valor()).version());
  }

  @Test
  void documentoDeChaveDeveCoincidirComTipoEPessoaDaConta() {
    var cpf = new ChavePix(TipoChavePix.CPF, "52998224725");
    var cnpj = new ChavePix(TipoChavePix.CNPJ, "00000000000191");
    assertTrue(cpf.titularidadeCompativel(TipoPessoa.PF, "52998224725"));
    assertFalse(cpf.titularidadeCompativel(TipoPessoa.PF, "11144477735"));
    assertTrue(cnpj.titularidadeCompativel(TipoPessoa.PJ, "00000000000191"));
    assertFalse(cnpj.titularidadeCompativel(TipoPessoa.PF, "00000000000191"));
  }
}