package br.com.cesbank.cesbank.dominio.operacoesbancarias.limitesconta;

import br.com.cesbank.cesbank.dominio.Autorizacao;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.ContaBancariaIdentificador;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.limitesconta.spi.*;
import dev.sauloaraujo.d5.framework.dominio.impl.AgregadoServicoAbstrato;
import dev.sauloaraujo.d5.framework.dominio.spi.ISegurancaServico;
import java.time.LocalDateTime;
import java.util.*;
import org.apache.commons.lang3.Validate;

public final class LimitesContaServico extends AgregadoServicoAbstrato<
    LimitesContaIdentificador, LimitesConta, LimitesContaAutorizacoes>
    implements ILimitesContaConsulta, ILimitesContaInicializacao {
  public static final String IDENTIFICADOR_INEXISTENTE_MODELO = "Limites da conta inexistentes: %s";
  private final ILimitesContaRepositorio limites;
  private final Optional<ITetosLimitesConsulta> tetos;
  private final Optional<ISegundoFatorLimites> segundoFator;

  public LimitesContaServico(ISegurancaServico seguranca, ILimitesContaRepositorio limites,
      Optional<ITetosLimitesConsulta> tetos, Optional<ISegundoFatorLimites> segundoFator) {
    super(seguranca, limites, "Limites da conta existentes: %s", IDENTIFICADOR_INEXISTENTE_MODELO);
    this.limites = Objects.requireNonNull(limites);
    this.tetos = Objects.requireNonNull(tetos);
    this.segundoFator = Objects.requireNonNull(segundoFator).map(SegundoFatorLimitesProxy::new);
  }

  @Override
  public LimitesContaAutorizacoes criarAutorizacoes(Optional<LimitesContaIdentificador> id) {
    Objects.requireNonNull(id);
    boolean permitido = getSegurancaServico().possuiAutorizacao(Autorizacao.USUARIO.name())
        || getSegurancaServico().possuiAutorizacao(Autorizacao.ADMINISTRADOR.name());
    return new LimitesContaAutorizacoes(permitido);
  }

  @Override
  public LimitesConta consultar(ContaBancariaIdentificador conta, ClienteLimites cliente) {
    validarAutorizacao(Optional.empty(), LimitesContaAutorizacoes::getConsultar);
    var agregado = limites.buscarPorConta(Objects.requireNonNull(conta));
    exigirCliente(agregado, Objects.requireNonNull(cliente));
    agregado.efetivar(LocalDateTime.now());
    limites.alterar(agregado);
    return agregado;
  }

  @Override
  public LimitesConta inicializar(ContaBancariaIdentificador conta, ClienteLimites cliente,
      ValoresLimites valores) {
    Objects.requireNonNull(conta);
    Objects.requireNonNull(cliente);
    Objects.requireNonNull(valores);
    try {
      limites.buscarPorConta(conta);
      throw new IllegalStateException("Limites da conta já inicializados: " + conta);
    } catch (NoSuchElementException inexistente) {
      var politica = tetos.orElseThrow(() -> new IllegalStateException(
          "Integração de tetos e carência indisponível"));
      validarTetos(valores, politica.consultar(cliente));
      return limites.incluir(new LimitesConta(Optional.empty(), conta, cliente, valores, List.of()));
    }
  }

  public LimitesConta solicitar(ContaBancariaIdentificador conta, ClienteLimites cliente,
      ValoresLimites valores, LocalDateTime instante) {
    validarAutorizacao(Optional.empty(), LimitesContaAutorizacoes::getSolicitar);
    Objects.requireNonNull(instante);
    var agregado = consultar(conta, cliente);
    var politica = tetos.orElseThrow(() -> new IllegalStateException(
        "Integração de tetos e carência indisponível"));
    validarTetos(valores, politica.consultar(agregado.getCliente()));
    agregado.solicitar(Objects.requireNonNull(valores), instante,
        instante.plusHours(politica.consultarCarenciaHoras(agregado.getCliente())));
    limites.alterar(agregado);
    return agregado;
  }

  public LimitesConta confirmar(LimitesContaIdentificador identificador, String cliente,
      String codigo, LocalDateTime instante) {
    validarAutorizacao(Optional.empty(), LimitesContaAutorizacoes::getConfirmar);
    Objects.requireNonNull(identificador);
    Objects.requireNonNull(instante);
    var agregado = limites.buscarPorIdentificador(identificador);
    exigirCliente(agregado, new ClienteLimites(Objects.requireNonNull(cliente)));
    var confirmacao = segundoFator.orElseThrow(() -> new IllegalStateException(
        "Integração de segundo fator indisponível")).verificar(Objects.requireNonNull(cliente),
        Objects.requireNonNull(codigo), instante);
    var politica = tetos.orElseThrow(() -> new IllegalStateException(
        "Integração de tetos e carência indisponível"));
    agregado.confirmar(confirmacao, instante,
        instante.plusHours(politica.consultarCarenciaHoras(agregado.getCliente())));
    limites.alterar(agregado);
    return agregado;
  }

  public List<AlteracaoLimites> historico(ContaBancariaIdentificador conta, ClienteLimites cliente) {
    validarAutorizacao(Optional.empty(), LimitesContaAutorizacoes::getHistorico);
    var agregado = consultar(conta, cliente);
    return agregado.getAlteracoes();
  }

  public List<AlteracaoLimites> historico(ContaBancariaIdentificador conta, ClienteLimites cliente,
      int indicePagina, int tamanhoPagina) {
    Validate.isTrue(indicePagina >= 0, "Índice de página inválido");
    Validate.isTrue(tamanhoPagina > 0 && tamanhoPagina <= 100, "Tamanho de página inválido");
    var itens = historico(conta, cliente);
    var inicio = Math.min(indicePagina * tamanhoPagina, itens.size());
    var fim = Math.min(inicio + tamanhoPagina, itens.size());
    return List.copyOf(itens.subList(inicio, fim));
  }

  private void exigirCliente(LimitesConta agregado, ClienteLimites cliente) {
    if (!agregado.getCliente().equals(cliente) && !limites.pertenceAo(agregado.getConta(),cliente)) throw new NoSuchElementException("Conta inexistente");
  }

  private static void validarTetos(ValoresLimites valores, TetosLimites tetos) {
    Objects.requireNonNull(valores);
    Objects.requireNonNull(tetos);
    Validate.isTrue(!valores.diario().maiorQue(tetos.diario()), "Limite diário excede o teto bancário");
    Validate.isTrue(!valores.porTransacao().maiorQue(tetos.porTransacao()), "Limite por transação excede o teto bancário");
    Validate.isTrue(!valores.noturno().maiorQue(tetos.noturno()), "Limite noturno excede o teto bancário");
    Validate.isTrue(!valores.saque().maiorQue(tetos.saque()), "Limite de saque excede o teto bancário");
  }
}
