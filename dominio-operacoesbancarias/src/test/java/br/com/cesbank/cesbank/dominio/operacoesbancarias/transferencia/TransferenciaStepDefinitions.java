package br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.spi.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.lancamentoconta.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.lancamentoconta.spi.ILancamentoContaRepositorio;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.spi.*;
import dev.sauloaraujo.d5.framework.dominio.spi.ISegurancaServico;
import io.cucumber.java.pt.*;
import java.time.*;
import java.util.*;
import org.mockito.ArgumentCaptor;

public class TransferenciaStepDefinitions {
  static final LocalDate DIA = LocalDate.of(2026, 12, 1);
  static final String ID_REQUISICAO = "ec9dfa64-7b3c-4a91-9f2e-426655440000";
  final ContaBancariaIdentificador idOrigem = new ContaBancariaIdentificador("1");
  final ContaBancariaIdentificador idDestino = new ContaBancariaIdentificador("2");
  final DadosBancarios dadosOrigem = DadosBancarios.cesbank("0001", "0001234567");
  final DadosBancarios dadosDestino = DadosBancarios.cesbank("0001", "0007654321");

  ISegurancaServico seguranca = mock(ISegurancaServico.class);
  IContaBancariaRepositorio contas = mock(IContaBancariaRepositorio.class);
  ITransferenciaRepositorio transferencias = mock(ITransferenciaRepositorio.class);
  ILancamentoContaRepositorio lancamentos = mock(ILancamentoContaRepositorio.class);
  IChavePixConsulta chavesPix = mock(IChavePixConsulta.class);
  Optional<LimitesTransferencia> limitesF7 = Optional.empty();
  Map<ContaBancariaIdentificador, ContaBancaria> banco = new HashMap<>();
  Map<String, DadosBancarios> vinculos = new HashMap<>();
  List<Transferencia> registradas = new ArrayList<>();
  List<LancamentoConta> lancados = new ArrayList<>();
  TransferenciaServico servico;
  ContaBancariaServico contaServico;
  Transferencia resultado;
  Transferencia original;
  PreviaTransferencia previa;
  PedidoTransferencia ultimoPedido;
  LimitesTransferencia limitesConfigurados;
  LancamentoContaServico lancamentoServico;
  ContaBancaria contaAberta;
  ResultadoMovimentacao movimentacao;
  RuntimeException erro;

  static ContaBancaria conta(
      ContaBancaria base, boolean ativa, String bloqueado, LimitesTransferencia limites) {
    return new ContaBancaria(
        base.getIdentificador(),
        base.getCliente(),
        base.getDadosBancarios(),
        base.getTipoConta(),
        base.getTitular(),
        ativa,
        base.getSaldo(),
        Dinheiro.reais(bloqueado),
        limites,
        base.getReferenciaAbertura());
  }

  static Instant as(String horario) {
    return DIA.atTime(LocalTime.parse(horario)).atZone(TransferenciaServico.FUSO).toInstant();
  }

  @Dado("um cliente autenticado com conta de origem ativa e saldo de {string}")
  public void prepararOrigem(String saldo) {
    when(seguranca.possuiAutorizacao(anyString())).thenReturn(true);
    banco.put(
        idOrigem,
        new ContaBancaria(
            Optional.of(idOrigem),
            "cliente1",
            dadosOrigem,
            TipoConta.CACC,
            new Titular("João da Silva", "98765432100"),
            true,
            Dinheiro.reais(saldo),
            Dinheiro.reais("0.00"),
            LimitesTransferencia.maximos(), Optional.empty()));
    when(contas.buscarPorIdentificador(any()))
        .thenAnswer(i -> Optional.ofNullable(banco.get(i.getArgument(0))).orElseThrow());
    when(contas.buscarPorDadosBancarios(any()))
        .thenAnswer(
            i ->
                banco.values().stream()
                    .filter(c -> c.getDadosBancarios().equals(i.getArgument(0)))
                    .findFirst()
                    .orElseThrow());
    when(transferencias.incluir(any()))
        .thenAnswer(
            i -> {
              registradas.add(i.getArgument(0));
              return i.getArgument(0);
            });
    when(transferencias.existePorIdRequisicao(any()))
        .thenAnswer(
            i -> registradas.stream().anyMatch(t -> t.getIdRequisicao().equals(i.getArgument(0))));
    when(transferencias.buscarPorIdRequisicao(any()))
        .thenAnswer(
            i ->
                registradas.stream()
                    .filter(t -> t.getIdRequisicao().equals(i.getArgument(0)))
                    .findFirst()
                    .orElseThrow());
    when(transferencias.somarTransferidoPorContaOrigem(any(), any(), any()))
        .thenReturn(Dinheiro.reais("0.00"));
    when(lancamentos.somarDebitosPorReferencia(any(), any(), any(), any())).thenReturn(Dinheiro.reais("0.00"));
    when(lancamentos.incluir(any()))
        .thenAnswer(
            i -> {
              LancamentoConta l = i.getArgument(0);
              var salvo =
                  new LancamentoConta(
                      Optional.of(new LancamentoContaIdentificador("L" + (lancados.size() + 1))),
                      l.getConta(),
                      l.getNatureza(),
                      l.getTipo(),
                      l.getValor(),
                      l.getInstante(),
                      l.getReferencia(),
                      l.getDescricao());
              lancados.add(salvo);
              return salvo;
            });
    lancamentoServico = new LancamentoContaServico(seguranca, lancamentos, contas);
    when(chavesPix.resolver(any(), anyString()))
        .thenAnswer(
            i ->
                Optional.ofNullable(vinculos.get((String) i.getArgument(1)))
                    .orElseThrow(ChavePixNaoEncontradaExcecao::new));
    IClienteOperacoesConsulta identidade = () -> "cliente1";
    servico =
        new TransferenciaServico(
            seguranca,
            transferencias,
            contas,
            lancamentos,
            Optional.of(identidade),
            Optional.of(chavesPix),
            Optional.of(c -> limitesF7));
    contaServico = new ContaBancariaServico(seguranca, contas, Optional.of(identidade));
  }

  @Dado("uma conta de destino ativa de {string} com CPF {string}")
  public void prepararDestino(String nome, String cpf) {
    banco.put(
        idDestino,
        new ContaBancaria(
            Optional.of(idDestino),
            "cliente2",
            dadosDestino,
            TipoConta.CACC,
            new Titular(nome, cpf),
            true,
            Dinheiro.reais("0.00"),
            Dinheiro.reais("0.00"),
            LimitesTransferencia.maximos(), Optional.empty()));
  }

  @Dado("que a chave {word} {string} está vinculada à conta de destino")
  public void vincular(String tipo, String chave) {
    vinculos.put(TipoChavePix.valueOf(tipo).normalizar(chave), dadosDestino);
  }

  @Dado("que a conta de destino está inativa")
  public void destinoInativo() {
    var d = banco.get(idDestino);
    banco.put(idDestino, conta(d, false, "0.00", d.getLimites()));
  }

  @Dado("que a conta de origem tem {string} bloqueados")
  public void bloquear(String valor) {
    var o = banco.get(idOrigem);
    banco.put(idOrigem, conta(o, true, valor, o.getLimites()));
  }

  @Dado("que a conta de origem tem limites diário {string}, por transação {string} e noturno {string}")
  public void limites(String diario, String porTransacao, String noturno) {
    var o = banco.get(idOrigem);
    banco.put(
        idOrigem,
        conta(
            o,
            true,
            "0.00",
            new LimitesTransferencia(
                Dinheiro.reais(diario), Dinheiro.reais(porTransacao), Dinheiro.reais(noturno))));
  }

  @Dado("que a conta de origem já transferiu {string} hoje")
  public void transferidoHoje(String valor) {
    when(transferencias.somarTransferidoPorContaOrigem(eq(idOrigem), any(), any()))
        .thenReturn(Dinheiro.reais(valor));
  }

  @Dado("que a configuração de limites define diário {string}, por transação {string} e noturno {string}")
  public void limitesConfiguracao(String diario, String porTransacao, String noturno) {
    limitesF7 =
        Optional.of(
            new LimitesTransferencia(
                Dinheiro.reais(diario), Dinheiro.reais(porTransacao), Dinheiro.reais(noturno)));
  }

  @Dado("que a conta de origem já pagou {string} em boletos hoje")
  public void boletosHoje(String valor) {
    when(
            lancamentos.somarDebitosPorReferencia(
                eq(idOrigem), eq(LancamentoConta.PREFIXO_REFERENCIA_BOLETO), any(), any()))
        .thenReturn(Dinheiro.reais(valor));
  }

  @Então("um débito de boleto de {string} às {string} é recusado com o código {string}")
  public void debitoBoleto(String valor, String horario, String codigo) {
    var recusa = servico.avaliarDebitoDiario(banco.get(idOrigem), Dinheiro.reais(valor), as(horario));
    assertEquals(codigo, recusa.orElseThrow().getCodigo());
  }

  @Dado("que o primeiro identificador gerado já existe")
  public void colisao() {
    when(transferencias.existePorIdentificador(any())).thenReturn(true, false);
  }

  @Dado("uma transferência de {string} já confirmada para a conta de destino")
  public void jaConfirmada(String valor) {
    transferirParaConta(valor, "14:00");
    original = resultado;
  }

  void executar(String valor, DestinoProvider destino, String horario, boolean confirmado) {
    try {
      ultimoPedido =
          new PedidoTransferencia(
              new IdRequisicao(ID_REQUISICAO),
              idOrigem,
              destino.criar(),
              Dinheiro.reais(valor),
              confirmado);
      resultado = servico.transferir(ultimoPedido, as(horario));
    } catch (RuntimeException e) {
      erro = e;
    }
  }

  interface DestinoProvider {
    DestinoTransferencia criar();
  }

  @Quando("confirmo a transferência de {string} para a chave {word} {string} às {string}")
  public void transferirParaChave(String valor, String tipo, String chave, String horario) {
    executar(
        valor,
        () -> DestinoTransferencia.porChave(TipoChavePix.valueOf(tipo), chave),
        horario,
        true);
  }

  @Quando("confirmo a transferência de {string} para a conta de destino às {string}")
  public void transferirParaConta(String valor, String horario) {
    executar(valor, () -> DestinoTransferencia.porDadosBancarios(dadosDestino), horario, true);
  }

  @Quando("confirmo a transferência de {string} para a agência {string} e conta {string} às {string}")
  public void transferirParaDados(String valor, String agencia, String numero, String horario) {
    executar(
        valor,
        () -> DestinoTransferencia.porDadosBancarios(DadosBancarios.cesbank(agencia, numero)),
        horario,
        true);
  }

  @Quando("confirmo a transferência de {string} para a própria conta de origem às {string}")
  public void transferirParaOrigem(String valor, String horario) {
    executar(valor, () -> DestinoTransferencia.porDadosBancarios(dadosOrigem), horario, true);
  }

  @Quando("envio a transferência de {string} para a conta de destino sem confirmar")
  public void semConfirmar(String valor) {
    executar(valor, () -> DestinoTransferencia.porDadosBancarios(dadosDestino), "14:00", false);
  }

  @Quando("peço a prévia da transferência para a conta de destino")
  public void pedirPrevia() {
    previa =
        servico.previsualizar(idOrigem, DestinoTransferencia.porDadosBancarios(dadosDestino));
  }

  @Quando("reenvio a mesma requisição")
  public void reenviar() {
    resultado = null;
    try {
      resultado = servico.transferir(ultimoPedido, as("14:05"));
    } catch (RuntimeException e) {
      erro = e;
    }
  }

  @Quando("reenvio a requisição com o valor {string}")
  public void reenviarOutroValor(String valor) {
    transferirParaConta(valor, "14:05");
  }

  @Quando("configuro os limites diário {string}, por transação {string} e noturno {string}")
  public void configurar(String diario, String porTransacao, String noturno) {
    try {
      limitesConfigurados =
          new LimitesTransferencia(
              Dinheiro.reais(diario), Dinheiro.reais(porTransacao), Dinheiro.reais(noturno));
      contaServico.configurarLimites(idOrigem, limitesConfigurados);
    } catch (RuntimeException e) {
      erro = e;
    }
  }

  String clienteAgendado;

  TransferenciaServico servicoSemSessao() {
    return new TransferenciaServico(
        mock(ISegurancaServico.class),
        transferencias,
        contas,
        lancamentos,
        Optional.empty(),
        Optional.of(chavesPix),
        Optional.of(c -> limitesF7));
  }

  void executarAgendada(String horario) {
    resultado = null;
    try {
      resultado = servicoSemSessao().transferirAgendada(clienteAgendado, ultimoPedido, as(horario));
    } catch (RuntimeException e) {
      erro = e;
    }
  }

  @Quando("a execução agendada do cliente {string} transfere {string} para a conta de destino às {string}")
  public void transferirAgendada(String cliente, String valor, String horario) {
    clienteAgendado = cliente;
    ultimoPedido =
        new PedidoTransferencia(
            new IdRequisicao(ID_REQUISICAO),
            idOrigem,
            DestinoTransferencia.porDadosBancarios(dadosDestino),
            Dinheiro.reais(valor),
            true);
    executarAgendada(horario);
  }

  @Dado("que a execução agendada do cliente {string} já transferiu {string} para a conta de destino")
  public void agendadaJaEfetivada(String cliente, String valor) {
    transferirAgendada(cliente, valor, "14:00");
    original = resultado;
  }

  @Quando("a execução agendada tenta novamente a mesma ocorrência às {string}")
  public void tentarNovamente(String horario) {
    executarAgendada(horario);
  }

  @Quando("os valores bloqueados são liberados e a execução agendada tenta novamente às {string}")
  public void liberarETentarNovamente(String horario) {
    var o = banco.get(idOrigem);
    banco.put(idOrigem, conta(o, true, "0.00", o.getLimites()));
    executarAgendada(horario);
  }

  @Então("a execução agendada é recusada com o código {string} sem registro nem movimentação")
  public void agendadaRecusada(String codigo) {
    assertNull(erro);
    assertEquals(SituacaoTransacao.REJEITADA, resultado.getSituacao());
    assertEquals(codigo, resultado.getRecusa().orElseThrow().getCodigo());
    assertTrue(registradas.isEmpty());
    assertTrue(lancados.isEmpty());
    verify(transferencias, never()).incluir(any());
    verify(contas, never()).alterar(any());
  }

  @Então("a transferência fica {string}")
  public void situacao(String situacao) {
    assertNull(erro);
    assertEquals(SituacaoTransacao.valueOf(situacao), resultado.getSituacao());
  }

  @Então("a transferência fica {string} com o código {string}")
  public void rejeitada(String situacao, String codigo) {
    situacao(situacao);
    assertEquals(codigo, resultado.getRecusa().orElseThrow().getCodigo());
    assertTrue(resultado.getComprovante().isEmpty());
    assertTrue(registradas.contains(resultado));
  }

  @Então("o comprovante registra a forma {string} e o documento do recebedor {string}")
  public void comprovante(String forma, String documento) {
    var c = resultado.getComprovante().orElseThrow();
    assertEquals(FormaDestino.valueOf(forma), c.forma());
    assertEquals(documento, c.recebedor().documento());
    assertEquals(resultado.getIdentificador().orElseThrow(), c.identificador());
    assertEquals("****4321", c.recebedor().conta());
    assertEquals(Dinheiro.reais("150.00"), c.valor());
  }

  @Então("a requisição é recusada com {string}")
  public void recusada(String trecho) {
    assertNotNull(erro);
    assertTrue(
        Objects.requireNonNull(erro.getMessage()).contains(trecho),
        () -> "Mensagem inesperada: " + erro.getMessage());
  }

  @Então("nenhuma transferência é registrada")
  public void nenhumaRegistrada() {
    verify(transferencias, never()).incluir(any());
    verify(contas, never()).alterar(any());
  }

  @Então("nenhuma conta é alterada")
  public void nenhumaAlterada() {
    verify(contas, never()).alterar(any());
    verify(lancamentos, never()).incluir(any());
  }

  @Então("a prévia exibe o nome {string}, o documento {string}, a instituição {string} e o tipo {string}")
  public void conferirPrevia(String nome, String documento, String instituicao, String tipo) {
    assertEquals(nome, previa.nomeRecebedor());
    assertEquals(documento, previa.documentoRecebedor());
    assertEquals(instituicao, previa.instituicao());
    assertEquals(TipoConta.valueOf(tipo), previa.tipoConta());
    verify(transferencias, never()).incluir(any());
  }

  @Então("a conta de origem fica com saldo {string} e a de destino com {string}")
  public void saldos(String origem, String destino) {
    assertEquals(Dinheiro.reais(origem), banco.get(idOrigem).getSaldo());
    assertEquals(Dinheiro.reais(destino), banco.get(idDestino).getSaldo());
    verify(contas).alterar(banco.get(idOrigem));
    verify(contas).alterar(banco.get(idDestino));
    var ordem = inOrder(contas);
    ordem.verify(contas).bloquear(idOrigem);
    ordem.verify(contas).bloquear(idDestino);
  }

  @Então("são registrados um lançamento de débito e um de crédito de {string}")
  public void lancamentosRegistrados(String valor) {
    assertEquals(2, lancados.size());
    var referencia = resultado.getIdentificador().orElseThrow().toString();
    var debito = lancados.get(0);
    var credito = lancados.get(1);
    assertEquals(NaturezaLancamento.DEBITO, debito.getNatureza());
    assertEquals(idOrigem, debito.getConta());
    assertEquals(NaturezaLancamento.CREDITO, credito.getNatureza());
    assertEquals(idDestino, credito.getConta());
    lancados.forEach(
        l -> {
          assertEquals(Dinheiro.reais(valor), l.getValor());
          assertEquals(referencia, l.getReferencia());
          assertEquals(TipoLancamento.TRANSFERENCIA_MESMA_INSTITUICAO, l.getTipo());
        });
  }

  @Então("o resultado original é devolvido sem nova movimentação")
  public void resultadoOriginal() {
    assertNull(erro);
    assertSame(original, resultado);
    verify(transferencias, times(1)).incluir(any());
    verify(contas, times(2)).alterar(any());
    assertEquals(Dinheiro.reais("4850.00"), banco.get(idOrigem).getSaldo());
  }

  @Então("o identificador da transferência tem 32 caracteres no formato do Anexo A.4")
  public void formatoIdentificador() {
    var id = resultado.getIdentificador().orElseThrow().toString();
    assertEquals(IdentificadorPontaAPonta.TAMANHO, id.length());
    assertTrue(id.matches(IdentificadorPontaAPonta.FORMATO));
    assertTrue(id.startsWith("E" + DadosBancarios.INSTITUICAO_CESBANK + "202612011700"));
  }

  @Então("o identificador é diferente do já existente")
  public void identificadorUnico() {
    var gerados = ArgumentCaptor.forClass(IdentificadorPontaAPonta.class);
    verify(transferencias, times(2)).existePorIdentificador(gerados.capture());
    assertNotEquals(gerados.getAllValues().get(0), gerados.getAllValues().get(1));
    assertEquals(gerados.getAllValues().get(1), resultado.getIdentificador().orElseThrow());
  }

  @Então("o histórico registra {string} e {string}")
  public void historico(String primeira, String segunda) {
    assertEquals(
        List.of(SituacaoTransacao.valueOf(primeira), SituacaoTransacao.valueOf(segunda)),
        resultado.getHistorico().stream().map(RegistroSituacao::situacao).toList());
  }

  @Então("a transferência não pode ser rejeitada depois de efetivada")
  public void naoRejeita() {
    assertThrows(
        IllegalStateException.class,
        () -> resultado.rejeitar(RecusaMovimentacao.SALDO_INSUFICIENTE, as("15:00")));
  }

  @Então("a transferência pode ser devolvida com o motivo {string}")
  public void devolve(String motivo) {
    resultado.devolver(MotivoDevolucao.valueOf(motivo), as("15:00"));
    assertEquals(SituacaoTransacao.DEVOLVIDA, resultado.getSituacao());
    assertEquals(3, resultado.getHistorico().size());
    assertEquals(MotivoDevolucao.valueOf(motivo), resultado.getMotivoDevolucao().orElseThrow());
    assertThrows(
        IllegalStateException.class,
        () -> resultado.devolver(MotivoDevolucao.valueOf(motivo), as("15:01")));
  }

  @Então("a conta passa a ter esses limites")
  public void limitesConfigurados() {
    assertNull(erro);
    assertEquals(limitesConfigurados, banco.get(idOrigem).getLimites());
    verify(contas).bloquear(idOrigem);
    verify(contas).alterar(banco.get(idOrigem));
  }

  @Quando(
      "o cadastro pede a abertura {string} para o cliente {string} com limites diário {string},"
          + " por transação {string} e noturno {string}")
  public void abrir(
      String referencia, String cliente, String diario, String porTransacao, String noturno) {
    when(contas.incluir(any()))
        .thenAnswer(
            i -> {
              ContaBancaria c = i.getArgument(0);
              var id = new ContaBancariaIdentificador("9");
              var salva =
                  new ContaBancaria(
                      Optional.of(id),
                      c.getCliente(),
                      c.getDadosBancarios(),
                      c.getTipoConta(),
                      c.getTitular(),
                      c.isAtiva(),
                      c.getSaldo(),
                      c.getBloqueado(),
                      c.getLimites(),
                      c.getReferenciaAbertura());
              banco.put(id, salva);
              return salva;
            });
    contaAberta =
        contaServico.abrir(
            referencia,
            cliente,
            TipoConta.CACC,
            new Titular("Ana Lima", "11122233344"),
            LimitesTransferencia.limitadosAosTetos(
                new java.math.BigDecimal(diario),
                new java.math.BigDecimal(porTransacao),
                new java.math.BigDecimal(noturno)));
  }

  @Então("é criada uma conta ativa na agência {string} com saldo {string}")
  public void contaCriada(String agencia, String saldo) {
    assertTrue(contaAberta.isAtiva());
    assertEquals(agencia, contaAberta.getDadosBancarios().agencia());
    assertEquals(10, contaAberta.getDadosBancarios().numero().length());
    assertTrue(contaAberta.getDadosBancarios().isCesbank());
    assertEquals(Dinheiro.reais(saldo), contaAberta.getSaldo());
    assertEquals(Optional.of("a1"), contaAberta.getReferenciaAbertura());
  }

  @Então("a conta tem limites diário {string}, por transação {string} e noturno {string}")
  public void limitesDaConta(String diario, String porTransacao, String noturno) {
    assertEquals(
        new LimitesTransferencia(
            Dinheiro.reais(diario), Dinheiro.reais(porTransacao), Dinheiro.reais(noturno)),
        contaAberta.getLimites());
  }

  @Dado("que a abertura {string} já criou a conta {string} do cliente {string}")
  public void aberturaExistente(String referencia, String conta, String cliente) {
    var existente = banco.get(new ContaBancariaIdentificador(conta));
    assertEquals(cliente, existente.getCliente());
    when(contas.existePorReferenciaAbertura(referencia)).thenReturn(true);
    when(contas.buscarPorReferenciaAbertura(referencia)).thenReturn(existente);
  }

  @Então("a conta devolvida é {string} e nenhuma conta é incluída")
  public void mesmaConta(String conta) {
    assertEquals(new ContaBancariaIdentificador(conta), contaAberta.getIdentificador().orElseThrow());
    verify(contas, never()).incluir(any());
  }

  void movimentar(NaturezaLancamento natureza, String valor, String referencia) {
    movimentacao =
        lancamentoServico.movimentar(
            idOrigem,
            natureza,
            Dinheiro.reais(valor),
            referencia,
            TipoLancamento.EMPRESTIMO,
            "Movimentação de empréstimo",
            as("14:00"));
  }

  @Quando("outro contexto debita {string} da conta de origem com a referência {string}")
  public void debitarIntegracao(String valor, String referencia) {
    movimentar(NaturezaLancamento.DEBITO, valor, referencia);
  }

  @Quando("outro contexto credita {string} na conta de origem com a referência {string}")
  public void creditarIntegracao(String valor, String referencia) {
    movimentar(NaturezaLancamento.CREDITO, valor, referencia);
  }

  @Dado(
      "que outro contexto já creditou a conta de origem com a referência {string} no lançamento"
          + " {string}")
  public void creditoExistente(String referencia, String lancamento) {
    when(lancamentos.existePorReferencia(idOrigem, NaturezaLancamento.CREDITO, referencia))
        .thenReturn(true);
    when(lancamentos.identificarPorReferencia(idOrigem, NaturezaLancamento.CREDITO, referencia))
        .thenReturn(new LancamentoContaIdentificador(lancamento));
  }

  @Então("a movimentação responde {string}")
  public void situacaoMovimentacao(String situacao) {
    assertEquals(SituacaoMovimentacao.valueOf(situacao), movimentacao.situacao());
  }

  @Então("a movimentação responde {string} com o lançamento {string}")
  public void movimentacaoOriginal(String situacao, String lancamento) {
    situacaoMovimentacao(situacao);
    assertEquals(
        Optional.of(new LancamentoContaIdentificador(lancamento)), movimentacao.lancamento());
  }

  @Então("a conta de origem fica com saldo {string} e um lançamento de crédito do tipo {string}")
  public void creditoRegistrado(String saldo, String tipo) {
    assertEquals(Dinheiro.reais(saldo), banco.get(idOrigem).getSaldo());
    assertEquals(1, lancados.size());
    assertEquals(NaturezaLancamento.CREDITO, lancados.getFirst().getNatureza());
    assertEquals(TipoLancamento.valueOf(tipo), lancados.getFirst().getTipo());
    assertEquals(movimentacao.lancamento(), lancados.getFirst().getIdentificador());
    verify(contas).alterar(banco.get(idOrigem));
  }

  @Então("a configuração é recusada")
  public void configuracaoRecusada() {
    assertInstanceOf(IllegalArgumentException.class, erro);
    verify(contas, never()).alterar(any());
    assertEquals(LimitesTransferencia.maximos(), banco.get(idOrigem).getLimites());
  }
}
