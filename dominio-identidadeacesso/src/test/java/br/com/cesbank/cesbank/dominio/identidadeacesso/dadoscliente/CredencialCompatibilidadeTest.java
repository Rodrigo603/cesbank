package br.com.cesbank.cesbank.dominio.identidadeacesso.dadoscliente;

import static org.junit.jupiter.api.Assertions.*;

import java.util.*;
import org.junit.jupiter.api.Test;

class CredencialCompatibilidadeTest {
  @Test
  void preservaSenhaAntigaEHistoricoAoMigrarParaPbkdf2() {
    var antiga = Credencial.resumir("Senha9Forte", "sal-anterior");
    var credencial = new Credencial(antiga, List.of(), Optional.empty());
    assertTrue(credencial.confere("Senha9Forte"));
    assertFalse(credencial.confere("Incorreta8"));
    credencial.trocar("Outra8Segura");
    assertTrue(credencial.resumoAtual().resumo().startsWith("pbkdf2$"));
    assertTrue(credencial.confere("Outra8Segura"));
    assertFalse(credencial.confere("Senha9Forte"));
    assertTrue(credencial.jaUsada("Senha9Forte"));
    assertThrows(IllegalArgumentException.class, () -> credencial.trocar("Senha9Forte"));
  }

  @Test
  void novasCredenciaisPossuemSaisDiferentesSemAlterarOContratoDeConferencia() {
    var a = Credencial.deSenha("Senha9Forte");
    var b = Credencial.deSenha("Senha9Forte");
    assertNotEquals(a.resumoAtual(), b.resumoAtual());
    assertTrue(a.confere("Senha9Forte"));
    assertTrue(b.confere("Senha9Forte"));
  }
}
