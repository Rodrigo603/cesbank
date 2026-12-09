package br.com.cesbank.cesbank.dominio.investimentos.caixinha;

import br.com.cesbank.cesbank.dominio.investimentos.caixinha.spi.ICaixinhaRepositorio;
import br.com.cesbank.cesbank.dominio.Autorizacao;
import br.com.cesbank.cesbank.dominio.investimentos.aplicacao.AplicacaoServico;
import br.com.cesbank.cesbank.dominio.investimentos.produtoinvestimento.spi.IIndicadoresConsulta;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.spi.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.lancamentoconta.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.lancamentoconta.spi.ILancamentoContaRepositorio;
import dev.sauloaraujo.d5.framework.dominio.impl.AgregadoServicoAbstrato;
import dev.sauloaraujo.d5.framework.dominio.spi.ISegurancaServico;
import java.time.*;
import java.util.*;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.Validate;

public final class CaixinhaServico
    extends AgregadoServicoAbstrato<CaixinhaIdentificador, Caixinha, CaixinhaAutorizacoes> {
  public static final String IDENTIFICADOR_INEXISTENTE_MODELO = "Caixinha inexistente: %s";
  public static final int MAXIMO_ATIVAS = 20;
  private final ICaixinhaRepositorio caixinhas;
  private final IContaBancariaRepositorio contas;
  private final ILancamentoContaRepositorio lancamentos;
  private final Optional<IClienteOperacoesConsulta> identidade;
  private final Optional<IIndicadoresConsulta> indicadores;

  public CaixinhaServico(
      ISegurancaServico seguranca,
      ICaixinhaRepositorio caixinhas,
      IContaBancariaRepositorio contas,
      ILancamentoContaRepositorio lancamentos,
      Optional<IClienteOperacoesConsulta> identidade,
      Optional<IIndicadoresConsulta> indicadores) {
    super(seguranca, caixinhas, "Caixinha existente: %s", IDENTIFICADOR_INEXISTENTE_MODELO);
    this.caixinhas = Objects.requireNonNull(caixinhas);
    this.contas = Objects.requireNonNull(contas);
    this.lancamentos = Objects.requireNonNull(lancamentos);
    this.identidade = Objects.requireNonNull(identidade);
    this.indicadores = Objects.requireNonNull(indicadores);
  }

  public String clienteAutenticado() {
    return IClienteOperacoesConsulta.exigir(identidade);
  }

  private IIndicadoresConsulta indicadores() {
    return indicadores.orElseThrow(
        () -> new IllegalStateException(AplicacaoServico.INDICADORES_PENDENTES));
  }

  @Override
  public CaixinhaAutorizacoes criarAutorizacoes(Optional<CaixinhaIdentificador> id) {
    Objects.requireNonNull(id);
    boolean permitido = getSegurancaServico().possuiAutorizacao(Autorizacao.USUARIO.name())
        || getSegurancaServico().possuiAutorizacao(Autorizacao.ADMINISTRADOR.name());
    if (permitido && id.isPresent()) {
      var caixinha = caixinhas.buscarPorIdentificador(id.orElseThrow());
      if (!caixinha.getCliente().equals(clienteAutenticado()))
        throw new NoSuchElementException(IDENTIFICADOR_INEXISTENTE_MODELO.formatted(id.orElseThrow()));
    }
    return new CaixinhaAutorizacoes(permitido);
  }

  public Caixinha criar(
      ContaBancariaIdentificador conta, String nome, Optional<Dinheiro> meta, Instant instante) {
    Objects.requireNonNull(instante);
    validarAutorizacao(Optional.empty(), CaixinhaAutorizacoes::getIncluir);
    var cliente = clienteAutenticado();
    contaPropria(conta, cliente);
    Validate.validState(caixinhas.contarAtivasPorCliente(cliente) < MAXIMO_ATIVAS,
        "LimiteCaixinhas: Limite de 20 caixinhas ativas atingido");
    return caixinhas.incluir(
        Caixinha.criar(cliente, conta, nome, meta, AplicacaoServico.dataDe(instante)));
  }

  public Caixinha consultar(CaixinhaIdentificador id, Instant instante) {
    validarAutorizacao(Optional.of(id), CaixinhaAutorizacoes::getBuscar);
    var caixinha = caixinhas.buscarPorIdentificador(id);
    caixinha.apurar(AplicacaoServico.dataDe(instante), indicadores());
    return caixinha;
  }

  public List<Caixinha> pesquisar(Instant instante) {
    validarAutorizacao(Optional.empty(), CaixinhaAutorizacoes::getBuscar);
    var data = AplicacaoServico.dataDe(instante);
    var fonte = indicadores();
    return caixinhas.identificarPorCliente(clienteAutenticado()).stream()
        .map(caixinhas::buscarPorIdentificador)
        .peek(c -> c.apurar(data, fonte))
        .toList();
  }

  public Caixinha guardar(CaixinhaIdentificador id, Dinheiro valor, Instant instante) {
    var caixinha = bloquear(id, instante, CaixinhaAutorizacoes::getGuardar);
    var conta = contaPropria(caixinha.getConta(), caixinha.getCliente());
    caixinha.guardar(valor, instante);
    conta.debitar(valor,"Guardar na caixinha "+id+" em "+instante);
    contas.alterar(conta);
    lancamentos.incluir(lancamento(conta, NaturezaLancamento.DEBITO, valor, "Caixinha ", caixinha, instante));
    caixinhas.alterar(caixinha);
    return caixinha;
  }

  public Caixinha retirar(CaixinhaIdentificador id, Dinheiro valor, Instant instante) {
    var caixinha = bloquear(id, instante, CaixinhaAutorizacoes::getRetirar);
    caixinha.retirar(valor, instante);
    creditar(caixinha, valor, instante);
    caixinhas.alterar(caixinha);
    return caixinha;
  }

  public Dinheiro encerrar(CaixinhaIdentificador id, Instant instante) {
    var caixinha = bloquear(id, instante, CaixinhaAutorizacoes::getEncerrar);
    var valor = caixinha.encerrar(instante);
    if (valor.isPositivo()) creditar(caixinha, valor, instante);
    caixinhas.alterar(caixinha);
    return valor;
  }

  public void apurarRendimentos(LocalDate ate) {
    Objects.requireNonNull(ate);
    var fonte = indicadores();
    for (var id : caixinhas.identificarAtivas()) {
      caixinhas.bloquear(id);
      var caixinha = caixinhas.buscarPorIdentificador(id);
      caixinha.apurar(ate, fonte);
      caixinhas.alterar(caixinha);
    }
  }

  private Caixinha bloquear(
      CaixinhaIdentificador id,
      Instant instante,
      java.util.function.Predicate<CaixinhaAutorizacoes> acao) {
    Objects.requireNonNull(instante);
    validarAutorizacao(Optional.of(id), acao);
    caixinhas.bloquear(id);
    var caixinha = caixinhas.buscarPorIdentificador(id);
    caixinha.apurar(AplicacaoServico.dataDe(instante), indicadores());
    return caixinha;
  }

  private void creditar(Caixinha caixinha, Dinheiro valor, Instant instante) {
    var conta = contaPropria(caixinha.getConta(), caixinha.getCliente());
    conta.creditar(valor);
    contas.alterar(conta);
    lancamentos.incluir(
        lancamento(conta, NaturezaLancamento.CREDITO, valor, "Retirada da caixinha ", caixinha, instante));
  }

  private ContaBancaria contaPropria(ContaBancariaIdentificador id, String cliente) {
    ContaBancaria conta;
    try {
      contas.bloquear(id);
      conta = contas.buscarPorIdentificador(id);
    } catch (NoSuchElementException erro) {
      throw new NoSuchElementException(AplicacaoServico.CONTA_INEXISTENTE);
    }
    if (!conta.pertenceAo(cliente))
      throw new NoSuchElementException(AplicacaoServico.CONTA_INEXISTENTE);
    return conta;
  }

  private static LancamentoConta lancamento(
      ContaBancaria conta,
      NaturezaLancamento natureza,
      Dinheiro valor,
      String prefixo,
      Caixinha caixinha,
      Instant instante) {
    return new LancamentoConta(
        Optional.empty(),
        conta.getIdentificador().orElseThrow(),
        natureza,
        TipoLancamento.OUTROS,
        valor,
        instante,
        "CXN-" + caixinha.getIdentificador().orElseThrow() + "-" + natureza.name().charAt(0) + "-"
            + instante.toEpochMilli(),
        StringUtils.abbreviate(prefixo + caixinha.getNome(), LancamentoConta.TAMANHO_DESCRICAO));
  }
}
