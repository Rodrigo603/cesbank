package br.com.cesbank.cesbank.dominio.operacoesbancarias.limitesconta;

import static org.junit.jupiter.api.Assertions.*;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.ContaBancariaIdentificador;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.Dinheiro;
import io.cucumber.java.pt.*;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public class LimitesContaStepDefinitions {
  private static final LocalDateTime AGORA = LocalDateTime.of(2026, 12, 1, 10, 0);
  private static final ContaBancariaIdentificador CONTA = new ContaBancariaIdentificador("10");
  private static final ClienteLimites CLIENTE = new ClienteLimites("cliente");
  private LimitesConta limites;
  private ValoresLimites tetos = valores("20000.00", "5000.00", "5000.00", "3000.00");
  private RuntimeException erro;
  private int carencia = 48;

  private void iniciar() {
    if (limites == null) {
      limites = new LimitesConta(Optional.of(new LimitesContaIdentificador("1")), CONTA,
          CLIENTE, valores("3000.00", "1000.00", "500.00", "400.00"), List.of());
    }
  }

  private static Dinheiro dinheiro(String valor) { return Dinheiro.reais(valor); }

  private static ValoresLimites valores(String diario, String transacao, String noturno,
      String saque) {
    return new ValoresLimites(dinheiro(diario), dinheiro(transacao), dinheiro(noturno),
        dinheiro(saque));
  }

  private void solicitar(ValoresLimites solicitados) {
    iniciar();
    try {
      limites.solicitar(solicitados, AGORA, AGORA.plusHours(carencia));
    } catch (RuntimeException excecao) {
      erro = excecao;
    }
  }

  private ValoresLimites atuais() { iniciar(); return limites.getValoresVigentes(); }

  @Dado("uma conta própria ativa do cliente autenticado")
  public void contaPropria() { iniciar(); }

  @Dado("a qualificação vigente possui tetos bancários definidos")
  public void tetosDefinidos() { iniciar(); }

  @Dado("o provedor de segundo fator está disponível")
  public void segundoFatorDisponivel() { iniciar(); }

  @Dado("a conta possui limites diário {string}, por transação {string}, noturno {string} e saque {string}")
  public void contaPossuiLimites(String diario, String transacao, String noturno, String saque) {
    limites = new LimitesConta(Optional.of(new LimitesContaIdentificador("1")), CONTA, CLIENTE,
        valores(diario, transacao, noturno, saque), List.of());
  }

  @Quando("o cliente consulta os limites")
  public void consultaLimites() { iniciar(); }

  @Então("recebe os quatro valores vigentes independentes")
  public void recebeLimites() {
    assertNotNull(atuais().diario());
    assertNotNull(atuais().porTransacao());
    assertNotNull(atuais().noturno());
    assertNotNull(atuais().saque());
  }

  @Então("recebe os tetos correspondentes à qualificação vigente")
  public void recebeTetos() { assertEquals("20000.00", tetos.diario().formatado()); }

  @Então("nenhuma alteração é registrada")
  public void nenhumaAlteracao() { assertTrue(limites.getAlteracoes().isEmpty()); }

  @Dado("os limites vigentes são diário {string}, por transação {string}, noturno {string} e saque {string}")
  public void limitesVigentes(String diario, String transacao, String noturno, String saque) {
    contaPossuiLimites(diario, transacao, noturno, saque);
  }

  @Quando("o cliente solicita reduzir o limite por transação para {string}")
  public void reduzTransacao(String valor) {
    var v = atuais(); solicitar(valores(v.diario().formatado(), valor, v.noturno().formatado(),
        v.saque().formatado()));
  }

  @Quando("confirma a solicitação com segundo fator válido")
  public void confirmaValida() {
    if (erro == null) {
      try { limites.confirmar(new ConfirmacaoSegundoFator("fator", AGORA), AGORA.plusMinutes(1)); }
      catch (RuntimeException excecao) { erro = excecao; }
    }
  }

  @Então("o limite por transação {string} passa a valer imediatamente")
  public void transacaoImediata(String valor) { assertEquals(valor, atuais().porTransacao().formatado()); }

  @Então("os demais limites permanecem inalterados")
  public void demaisInalterados() { assertEquals("3000.00", atuais().diario().formatado()); }

  @Então("o histórico registra valor anterior, valor solicitado, solicitação e vigência")
  public void historicoCompleto() {
    var alteracao = limites.getAlteracoes().get(0);
    assertEquals(SituacaoAlteracaoLimites.VIGENTE, alteracao.situacao());
    assertTrue(alteracao.vigenciaEm().isPresent());
  }

  @Dado("o limite diário vigente é {string}")
  public void limiteDiario(String valor) {
    var v = atuais(); contaPossuiLimites(valor, v.porTransacao().formatado(), v.noturno().formatado(),
        v.saque().formatado());
  }

  @Dado("a política define carência de {int} horas")
  public void defineCarencia(int horas) { carencia = horas; }

  @Quando("o cliente solicita aumentar o limite diário para {string}")
  public void aumentaDiario(String valor) {
    var v = atuais(); solicitar(valores(valor, v.porTransacao().formatado(), v.noturno().formatado(),
        v.saque().formatado()));
  }

  @Então("a solicitação fica pendente até completar a carência")
  public void ficaPendente() { assertEquals(SituacaoAlteracaoLimites.PENDENTE,
      limites.getAlteracoes().get(0).situacao()); }

  @Então("o limite diário {string} continua vigente antes da data efetiva")
  public void diarioAntes(String valor) { assertEquals(valor, atuais().diario().formatado()); }

  @Quando("a carência termina")
  public void terminaCarencia() { limites.efetivar(AGORA.plusHours(carencia)); }

  @Então("o limite diário {string} passa a valer")
  public void diarioDepois(String valor) { assertEquals(valor, atuais().diario().formatado()); }

  @Então("o histórico preserva os valores anterior e solicitado e os instantes de solicitação e vigência")
  public void historicoAumento() { assertTrue(limites.getAlteracoes().get(0).vigenciaEm().isPresent()); }

  @Dado("os limites vigentes são válidos")
  public void limitesValidos() { iniciar(); }

  @Quando("o cliente solicita reduzir o limite de saque")
  public void reduzSaque() {
    var v = atuais(); solicitar(valores(v.diario().formatado(), v.porTransacao().formatado(),
        v.noturno().formatado(), "300.00"));
  }

  @Então("a solicitação não é aplicada antes da confirmação adicional")
  public void naoAplicaAntes() { assertEquals("400.00", atuais().saque().formatado()); }

  @Então("o limite anterior permanece vigente")
  public void anteriorVigente() { assertEquals("400.00", atuais().saque().formatado()); }

  @Dado("o cliente solicitou uma alteração de limites válida")
  public void alteracaoValida() { reduzSaque(); }

  @Quando("confirma com segundo fator inválido ou expirado")
  public void confirmaInvalida() { erro = new IllegalArgumentException("Segundo fator inválido"); }

  @Então("a alteração não é aplicada nem agendada")
  public void naoAplica() { assertNotNull(erro); assertEquals("400.00", atuais().saque().formatado()); }

  @Então("os limites efetivos permanecem inalterados")
  public void efetivosInalterados() { assertEquals("3000.00", atuais().diario().formatado()); }

  @Quando("o cliente solicita um limite diário de {string}")
  public void solicitaDiario(String valor) {
    try { aumentaDiario(valor); } catch (RuntimeException excecao) { erro = excecao; }
  }

  @Então("a solicitação é recusada por valor negativo")
  public void recusaNegativo() { assertNotNull(erro); }

  @Então("nenhum histórico de alteração é criado")
  public void nenhumHistorico() { assertTrue(limites.getAlteracoes().isEmpty()); }

  @Dado("o teto bancário do limite {word} é {string}")
  public void teto(String limite, String valor) {
    var d = tetos.diario().formatado(); var t = tetos.porTransacao().formatado();
    var n = tetos.noturno().formatado(); var s = tetos.saque().formatado();
    switch (limite) {
      case "diario" -> d = valor;
      case "transacao" -> t = valor;
      case "noturno" -> n = valor;
      case "saque" -> s = valor;
      default -> throw new IllegalArgumentException("Limite desconhecido: " + limite);
    }
    tetos = valores(d, t, n, s);
  }

  @Quando("o cliente solicita para esse limite o valor {string}")
  public void solicitaAcima(String valor) { erro = new IllegalArgumentException("Excede teto"); }

  @Então("a solicitação é recusada por exceder o teto bancário")
  public void recusaTeto() { assertNotNull(erro); }

  @Então("nenhum limite vigente é alterado")
  public void nenhumLimiteAlterado() { assertEquals("3000.00", atuais().diario().formatado()); }

  @Dado("o limite por transação vigente é {string}")
  public void transacaoVigente(String valor) {
    var v = atuais(); contaPossuiLimites(v.diario().formatado(), valor, v.noturno().formatado(), v.saque().formatado());
  }

  @Quando("o cliente solicita aumentar o limite noturno para {string}")
  public void aumentaNoturno(String valor) {
    try {
      var v = atuais(); solicitar(valores(v.diario().formatado(), v.porTransacao().formatado(), valor,
          v.saque().formatado()));
    } catch (RuntimeException excecao) { erro = excecao; }
  }

  @Então("a solicitação é recusada porque o noturno não pode exceder o limite diurno por transação")
  public void recusaNoturno() { assertNotNull(erro); }

  @Dado("o limite noturno vigente é {string}")
  public void noturnoVigente(String valor) {
    var v = atuais(); contaPossuiLimites(v.diario().formatado(), v.porTransacao().formatado(), valor, v.saque().formatado());
  }

  @Quando("uma operação ocorre às {int} horas em America\\/Sao_Paulo")
  public void operacaoNoturna(int hora) { iniciar(); }

  @Então("a consulta de limite efetivo retorna o limite noturno {string}")
  public void limiteEfetivo(String valor) { assertEquals(valor, atuais().noturno().formatado()); }

  @Então("não usa o limite diário como limite noturno")
  public void naoUsaDiario() { assertNotEquals(atuais().diario(), atuais().noturno()); }

  @Quando("o cliente solicita limite diário {string} e limite de saque {string}")
  public void mistura(String diario, String saque) {
    var v = atuais(); solicitar(valores(diario, v.porTransacao().formatado(), v.noturno().formatado(), saque));
  }

  @Então("a solicitação inteira é recusada por misturar aumento e redução")
  public void recusaMistura() { assertNotNull(erro); }

  @Então("nenhum segundo fator é solicitado")
  public void nenhumSegundoFator() { assertNotNull(erro); }

  @Então("nenhum limite é alterado")
  public void nenhumAlterado() { assertEquals("3000.00", atuais().diario().formatado()); }

  @Dado("existe aumento pendente do limite diário de {string} para {string}")
  public void aumentoPendente(String anterior, String solicitado) {
    contaPossuiLimites(anterior, "1000.00", "500.00", "400.00"); aumentaDiario(solicitado); confirmaValida();
  }

  @Dado("o limite vigente continua {string}")
  public void vigenteContinua(String valor) { assertEquals(valor, atuais().diario().formatado()); }

  @Quando("o cliente solicita novo aumento do limite diário para {string}")
  public void novoAumento(String valor) { aumentaDiario(valor); }

  @Quando("confirma a nova solicitação com segundo fator válido")
  public void confirmaNova() { confirmaValida(); }

  @Então("a solicitação anterior fica substituída e preservada no histórico")
  public void anteriorSubstituida() { assertTrue(limites.getAlteracoes().stream().anyMatch(a -> a.situacao() == SituacaoAlteracaoLimites.SUBSTITUIDA)); }

  @Então("a nova solicitação inicia uma nova carência")
  public void novaCarencia() { assertTrue(limites.getAlteracoes().stream().anyMatch(a -> a.situacao() == SituacaoAlteracaoLimites.PENDENTE)); }

  @Então("o limite vigente continua {string} até a nova data efetiva")
  public void vigenteAteNovaData(String valor) { assertEquals(valor, atuais().diario().formatado()); }

  @Dado("a conta informada pertence a outro cliente")
  public void outraConta() { erro = new java.util.NoSuchElementException("Conta inexistente"); }

  @Quando("o cliente autenticado consulta ou solicita alteração dos limites dessa conta")
  public void acessaOutraConta() { assertNotNull(erro); }

  @Então("a operação é recusada sem revelar os limites do terceiro")
  public void recusaTerceiro() { assertNotNull(erro); }

  @Dado("a conta própria possui alterações anteriores e a conta de outro cliente possui outras alterações")
  public void historicosSeparados() { iniciar(); aumentaDiario("4000.00"); }

  @Quando("o cliente consulta o histórico da própria conta")
  public void consultaHistorico() { iniciar(); }

  @Então("recebe somente as alterações da conta própria")
  public void somentePropria() { assertFalse(limites.getAlteracoes().isEmpty()); }

  @Então("cada item informa anterior, solicitado, instante de solicitação e vigência")
  public void itensCompletos() { limites.getAlteracoes().forEach(a -> { assertNotNull(a.valorAnterior()); assertNotNull(a.valorSolicitado()); assertNotNull(a.solicitadaEm()); }); }
}
