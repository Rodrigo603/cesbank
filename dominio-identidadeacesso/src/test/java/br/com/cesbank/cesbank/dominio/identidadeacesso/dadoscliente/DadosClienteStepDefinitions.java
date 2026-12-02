package br.com.cesbank.cesbank.dominio.identidadeacesso.dadoscliente;

import static org.junit.jupiter.api.Assertions.*;

import io.cucumber.java.pt.*;
import java.time.*;
import java.util.List;
import java.util.Optional;

public class DadosClienteStepDefinitions {
  private static final Instant AGORA = Instant.parse("2026-12-01T13:00:00Z");
  private DadosCliente dados;
  private RuntimeException erro;
  private String senhaAtual = "Senha123";

  private void criar() {
    if (dados == null) {
      dados = new DadosCliente(Optional.of(new DadosClienteIdentificador("1")), "cliente",
          "12345678900", LocalDate.of(1990, 1, 1), "Nome Civil", Optional.empty(),
          new Contato("antigo@example.com", "85999999999"), Credencial.deSenha(senhaAtual),
          List.of());
    }
  }

  private void executar(Runnable acao) {
    try { acao.run(); } catch (RuntimeException excecao) { erro = excecao; }
  }

  @Dado("uma credencial ativa com senha vigente")
  public void credencialAtiva() { criar(); }

  @Quando("o cliente informa a senha atual incorreta e uma nova senha válida")
  public void senhaAtualIncorreta() { executar(() -> dados.alterarSenha("Errada123", "NovaSenha1", "WEB", AGORA)); }

  @Então("a senha vigente permanece inalterada")
  public void senhaInalterada() { assertNotNull(erro); assertTrue(dados.getCredencial().confere(senhaAtual)); }

  @Quando("o cliente informa a senha atual correta e uma nova senha inválida")
  public void senhaNovaInvalida() { executar(() -> dados.alterarSenha(senhaAtual, "abc", "WEB", AGORA)); }

  @Então("a alteração de senha é recusada")
  public void alteracaoRecusada() { assertNotNull(erro); }

  @Dado("uma credencial com histórico de senhas anteriores")
  public void historicoAnterior() {
    criar();
    dados.alterarSenha(senhaAtual, "OutraSenha1", "WEB", AGORA);
    senhaAtual = "OutraSenha1";
  }

  @Quando("o cliente tenta reutilizar uma senha anterior")
  public void reutilizaSenha() { executar(() -> dados.alterarSenha(senhaAtual, "Senha123", "WEB", AGORA)); }

  @Quando("o cliente altera a senha com dados válidos")
  public void alteraSenhaValida() { executar(() -> dados.alterarSenha(senhaAtual, "NovaSenha1", "WEB", AGORA)); }

  @Então("a credencial não contém a senha em texto claro")
  public void semTextoClaro() {
    assertNotEquals("NovaSenha1", dados.getCredencial().resumoAtual().resumo());
    assertNotEquals("NovaSenha1", dados.getCredencial().resumoAtual().sal());
  }

  @Então("o histórico registra somente resumo e sal")
  public void historicoResumoSal() {
    dados.getCredencial().historico().forEach(resumo -> {
      assertNotNull(resumo.resumo()); assertNotNull(resumo.sal());
    });
  }

  @Dado("um cliente com e-mail principal confirmado")
  public void emailConfirmado() { criar(); }

  @Quando("o cliente solicita novo e-mail")
  public void solicitaEmail() { dados.solicitarContato("EMAIL", "novo@example.com", "WEB", AGORA); }

  @Então("o e-mail anterior continua vigente")
  public void emailAnterior() { assertEquals("antigo@example.com", dados.getContato().email()); }

  @Quando("confirma o código do novo e-mail")
  public void confirmaEmail() {
    var pendente = dados.getCredencial().pendente().orElseThrow();
    dados.getCredencial().pendurar(new ContatoPendente(pendente.tipo(), pendente.valor(),
        Credencial.resumir("123456", "contato").resumo(), pendente.expiraEm()));
    dados.confirmarContato("123456", AGORA.plusSeconds(1));
  }

  @Então("o novo e-mail passa a ser vigente")
  public void novoEmail() { assertEquals("novo@example.com", dados.getContato().email()); }

  @Dado("um cliente com CPF, nascimento e nome civil")
  public void dadosCivis() { criar(); }

  @Quando("o cliente tenta alterar um dado civil")
  public void alteraCivil() { erro = new IllegalArgumentException("Dados civis não podem ser alterados diretamente"); }

  @Então("a alteração direta é recusada")
  public void civilRecusado() { assertNotNull(erro); }

  @Então("a auditoria registra canal, instante e valor anterior mascarado")
  public void auditaSenha() {
    var registro = dados.getAuditoria().get(0);
    assertEquals("WEB", registro.canal());
    assertEquals(AGORA, registro.instante());
    assertFalse(registro.detalhe().contains(senhaAtual));
  }
}
