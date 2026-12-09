package br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia;

import br.com.cesbank.cesbank.dominio.Autorizacao;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.spi.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.lancamentoconta.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.lancamentoconta.spi.ILancamentoContaRepositorio;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.spi.*;
import dev.sauloaraujo.d5.framework.dominio.impl.AgregadoServicoAbstrato;
import dev.sauloaraujo.d5.framework.dominio.spi.ISegurancaServico;
import java.security.SecureRandom;
import java.time.*;
import java.util.*;
import java.util.random.RandomGenerator;
import org.apache.commons.lang3.*;

public final class TransferenciaServico
    extends AgregadoServicoAbstrato<
        IdentificadorPontaAPonta, Transferencia, TransferenciaAutorizacoes> {
  public static final String IDENTIFICADOR_INEXISTENTE_MODELO = "Transferência inexistente: %s";
  public static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");
  public static final int TENTATIVAS_IDENTIFICADOR = 5;
  public static final String MESMA_CONTA = "Origem e destino não podem ser a mesma conta";
  public static final String SEM_CONFIRMACAO = "Confirmação explícita do pagador obrigatória";
  public static final String ORIGEM_INEXISTENTE = "Conta de origem inexistente";
  public static final String REQUISICAO_DUPLICADA =
      "RequisicaoDuplicada: o identificador de requisição já foi processado com outros dados";
  public static final String CHAVE_PIX_PENDENTE =
      "Integração pendente: resolução de chave Pix (F001)";

  private final ITransferenciaRepositorio transferencias;
  private final IContaBancariaRepositorio contas;
  private final ILancamentoContaRepositorio lancamentos;
  private final Optional<IClienteOperacoesConsulta> identidade;
  private final Optional<IChavePixConsulta> chaves;
  private final Optional<ILimitesVigentesConsulta> limites;
  private final RandomGenerator aleatorio = new SecureRandom();

  public TransferenciaServico(
      ISegurancaServico seguranca,
      ITransferenciaRepositorio transferencias,
      IContaBancariaRepositorio contas,
      ILancamentoContaRepositorio lancamentos,
      Optional<IClienteOperacoesConsulta> identidade,
      Optional<IChavePixConsulta> chaves,
      Optional<ILimitesVigentesConsulta> limites) {
    super(
        seguranca, transferencias, "Transferência existente: %s", IDENTIFICADOR_INEXISTENTE_MODELO);
    this.transferencias = Objects.requireNonNull(transferencias);
    this.contas = Objects.requireNonNull(contas);
    this.lancamentos = Objects.requireNonNull(lancamentos);
    this.identidade = Objects.requireNonNull(identidade);
    this.chaves = Objects.requireNonNull(chaves);
    this.limites = Objects.requireNonNull(limites);
  }

  public String clienteAutenticado() {
    return IClienteOperacoesConsulta.exigir(identidade);
  }

  @Override
  public TransferenciaAutorizacoes criarAutorizacoes(Optional<IdentificadorPontaAPonta> id) {
    Objects.requireNonNull(id);
    boolean permitido =
        getSegurancaServico().possuiAutorizacao(Autorizacao.USUARIO.name())
            || getSegurancaServico().possuiAutorizacao(Autorizacao.ADMINISTRADOR.name());
    if (permitido && id.isPresent()) {
      var transferencia = transferencias.buscarPorIdentificador(id.orElseThrow());
      if (!transferencia.getCliente().equals(clienteAutenticado()) && !contas.buscarPorIdentificador(transferencia.getContaOrigem()).pertenceAo(clienteAutenticado()))
        throw new NoSuchElementException("Transferência inexistente");
    }
    return new TransferenciaAutorizacoes(permitido);
  }

  public PreviaTransferencia previsualizar(
      ContaBancariaIdentificador contaOrigem, DestinoTransferencia destino) {
    Objects.requireNonNull(contaOrigem);
    Objects.requireNonNull(destino);
    validarAutorizacao(Optional.empty(), TransferenciaAutorizacoes::getPrevisualizar);
    var origem = contaPropria(contaOrigem, clienteAutenticado());
    var recebedor = resolverDestino(destino);
    Validate.isTrue(!mesmaConta(origem, recebedor), MESMA_CONTA);
    if (!recebedor.isAtiva())
      throw new NoSuchElementException(RecusaMovimentacao.CONTA_INEXISTENTE_OU_INATIVA.mensagem());
    return PreviaTransferencia.de(recebedor, destino.forma());
  }

  public Transferencia transferir(PedidoTransferencia pedido, Instant instante) {
    Objects.requireNonNull(pedido);
    Objects.requireNonNull(instante);
    validarAutorizacao(Optional.empty(), TransferenciaAutorizacoes::getTransferir);
    Validate.isTrue(pedido.confirmado(), SEM_CONFIRMACAO);
    return executar(clienteAutenticado(), pedido, instante, true);
  }

  public Transferencia transferirAgendada(
      String cliente, PedidoTransferencia pedido, Instant instante) {
    Validate.notBlank(cliente, "Cliente obrigatório");
    Objects.requireNonNull(pedido);
    Objects.requireNonNull(instante);
    Validate.isTrue(pedido.confirmado(), SEM_CONFIRMACAO);
    return executar(cliente, pedido, instante, false);
  }

  private Transferencia executar(
      String cliente, PedidoTransferencia pedido, Instant instante, boolean registrarRecusa) {
    if (transferencias.existePorIdRequisicao(pedido.idRequisicao())) return reenvio(cliente, pedido);

    var origemId = identificadorDe(contaPropria(pedido.contaOrigem(), cliente));
    var destinoId = identificadorDe(resolverDestino(pedido.destino()));
    Validate.isTrue(!origemId.equals(destinoId), MESMA_CONTA);
    bloquearEmOrdem(origemId, destinoId);
    var origem = contas.buscarPorIdentificador(origemId);
    var destino = contas.buscarPorIdentificador(destinoId);

    var valor = pedido.valor();
    var transferencia =
        Transferencia.iniciar(
            gerarIdentificador(instante),
            pedido.idRequisicao(),
            cliente,
            origemId,
            destinoId,
            pedido.destino(),
            valor,
            instante);
    var recusa =
        destino.isAtiva()
            ? origem.avaliarDebito(
                valor,
                debitadoNoDia(origemId, instante),
                isNoturno(instante),
                limitesVigentes(origem))
            : Optional.of(RecusaMovimentacao.CONTA_INEXISTENTE_OU_INATIVA);
    if (recusa.isPresent()) {
      transferencia.rejeitar(recusa.orElseThrow(), instante);
      return registrarRecusa ? transferencias.incluir(transferencia) : transferencia;
    }

    origem.debitar(valor,"Transferência "+pedido.idRequisicao()+" para conta "+destinoId);
    destino.creditar(valor);
    contas.alterar(origem);
    contas.alterar(destino);
    registrarLancamentos(transferencia, origem, destino, instante);
    var identificador = transferencia.getIdentificador().orElseThrow();
    transferencia.efetivar(
        new Comprovante(
            identificador,
            instante,
            valor,
            pedido.destino().forma(),
            ParteComprovante.de(origem),
            ParteComprovante.de(destino)),
        instante);
    return transferencias.incluir(transferencia);
  }

  public static boolean isNoturno(Instant instante) {
    return LimitesTransferencia.isHorarioNoturno(instante.atZone(FUSO).toLocalTime());
  }

  private Transferencia reenvio(String cliente, PedidoTransferencia pedido) {
    var original = transferencias.buscarPorIdRequisicao(pedido.idRequisicao());
    Validate.validState(original.corresponde(cliente, pedido), REQUISICAO_DUPLICADA);
    return original;
  }

  private ContaBancaria contaPropria(ContaBancariaIdentificador id, String cliente) {
    ContaBancaria conta;
    try {
      conta = contas.buscarPorIdentificador(id);
    } catch (NoSuchElementException erro) {
      throw new NoSuchElementException(ORIGEM_INEXISTENTE);
    }
    if (!conta.pertenceAo(cliente)) throw new NoSuchElementException(ORIGEM_INEXISTENTE);
    return conta;
  }

  private ContaBancaria resolverDestino(DestinoTransferencia destino) {
    var dados =
        destino.forma() == FormaDestino.CHAVE_PIX
            ? chaves
                .orElseThrow(() -> new IllegalStateException(CHAVE_PIX_PENDENTE))
                .resolver(destino.tipoChave().orElseThrow(), destino.chave().orElseThrow())
            : destino.dadosBancarios().orElseThrow();
    var inexistente = RecusaMovimentacao.CONTA_INEXISTENTE_OU_INATIVA.mensagem();
    if (!Objects.requireNonNull(dados).isCesbank()) throw new NoSuchElementException(inexistente);
    try {
      return contas.buscarPorDadosBancarios(dados);
    } catch (NoSuchElementException erro) {
      throw new NoSuchElementException(inexistente);
    }
  }

  private static ContaBancariaIdentificador identificadorDe(ContaBancaria conta) {
    return conta.getIdentificador().orElseThrow();
  }

  private static boolean mesmaConta(ContaBancaria a, ContaBancaria b) {
    return identificadorDe(a).equals(identificadorDe(b));
  }

  private void bloquearEmOrdem(ContaBancariaIdentificador a, ContaBancariaIdentificador b) {
    Comparator<ContaBancariaIdentificador> ordem =
        Comparator.comparingInt((ContaBancariaIdentificador i) -> i.toString().length())
            .thenComparing(ContaBancariaIdentificador::toString);
    var primeira = ordem.compare(a, b) <= 0 ? a : b;
    contas.bloquear(primeira);
    contas.bloquear(primeira == a ? b : a);
  }

  private IdentificadorPontaAPonta gerarIdentificador(Instant instante) {
    for (int i = 0; i < TENTATIVAS_IDENTIFICADOR; i++) {
      var identificador =
          IdentificadorPontaAPonta.gerar(DadosBancarios.INSTITUICAO_CESBANK, instante, aleatorio);
      if (!transferencias.existePorIdentificador(identificador)) return identificador;
    }
    throw new IllegalStateException("Não foi possível gerar identificador de ponta a ponta único");
  }

  public LimitesTransferencia limitesVigentes(ContaBancaria conta) {
    Objects.requireNonNull(conta);
    return limites.flatMap(consulta -> consulta.consultar(conta)).orElse(conta.getLimites());
  }

  public Dinheiro debitadoNoDia(ContaBancariaIdentificador conta, Instant instante) {
    Objects.requireNonNull(conta);
    Objects.requireNonNull(instante);
    var dia = instante.atZone(FUSO).toLocalDate();
    var inicio = dia.atStartOfDay(FUSO).toInstant();
    var fim = dia.plusDays(1).atStartOfDay(FUSO).toInstant();
    return transferencias
        .somarTransferidoPorContaOrigem(conta, inicio, fim)
        .somar(lancamentos.somarDebitosPorReferencia(
                conta, LancamentoConta.PREFIXO_REFERENCIA_BOLETO, inicio, fim));
  }

  public Optional<RecusaMovimentacao> avaliarDebitoDiario(
      ContaBancaria conta, Dinheiro valor, Instant instante) {
    Objects.requireNonNull(conta);
    Objects.requireNonNull(valor);
    Objects.requireNonNull(instante);
    return limitesVigentes(conta)
        .avaliarDiario(valor, debitadoNoDia(conta.getIdentificador().orElseThrow(), instante));
  }

  private void registrarLancamentos(
      Transferencia transferencia, ContaBancaria origem, ContaBancaria destino, Instant instante) {
    var tipo =
        transferencia.getDestino().forma() == FormaDestino.CHAVE_PIX
            ? TipoLancamento.PIX
            : TipoLancamento.TRANSFERENCIA_MESMA_INSTITUICAO;
    var referencia = transferencia.getIdentificador().orElseThrow().toString();
    lancamentos.incluir(
        new LancamentoConta(
            Optional.empty(),
            identificadorDe(origem),
            NaturezaLancamento.DEBITO,
            tipo,
            transferencia.getValor(),
            instante,
            referencia,
            descricao("Transferência enviada para ", destino)));
    lancamentos.incluir(
        new LancamentoConta(
            Optional.empty(),
            identificadorDe(destino),
            NaturezaLancamento.CREDITO,
            tipo,
            transferencia.getValor(),
            instante,
            referencia,
            descricao("Transferência recebida de ", origem)));
  }

  private static String descricao(String prefixo, ContaBancaria conta) {
    return StringUtils.abbreviate(
        prefixo + conta.getTitular().nomeAbreviado(), LancamentoConta.TAMANHO_DESCRICAO);
  }
}
