package br.com.cesbank.cesbank.dominio.agendamentos.agendamento;

import br.com.cesbank.cesbank.dominio.Autorizacao;
import br.com.cesbank.cesbank.dominio.agendamentos.agendamento.spi.*;
import br.com.cesbank.cesbank.dominio.agendamentos.ocorrenciaexecucao.*;
import br.com.cesbank.cesbank.dominio.agendamentos.ocorrenciaexecucao.spi.*;
import dev.sauloaraujo.d5.framework.dominio.impl.AgregadoServicoAbstrato;
import dev.sauloaraujo.d5.framework.dominio.spi.ISegurancaServico;
import java.time.*;
import java.util.*;
import org.apache.commons.lang3.Validate;

public final class AgendamentoServico
    extends AgregadoServicoAbstrato<
        AgendamentoIdentificador, Agendamento, AgendamentoAutorizacoes> {
  public static final String IDENTIFICADOR_INEXISTENTE_MODELO = "Agendamento inexistente: %s";
  private final IAgendamentoRepositorio series;
  private final IOcorrenciaExecucaoRepositorio ocorrencias;
  private final Optional<IClienteAgendamentoConsulta> identidade;
  private final Optional<IContaAgendamentoConsulta> contas;
  private final Optional<ICalendarioBancario> calendario;

  public AgendamentoServico(
      ISegurancaServico seguranca,
      IAgendamentoRepositorio series,
      IOcorrenciaExecucaoRepositorio ocorrencias,
      Optional<IClienteAgendamentoConsulta> identidade,
      Optional<IContaAgendamentoConsulta> contas,
      Optional<ICalendarioBancario> calendario) {
    super(seguranca, series, "Agendamento existente: %s", IDENTIFICADOR_INEXISTENTE_MODELO);
    this.series = Objects.requireNonNull(series);
    this.ocorrencias = Objects.requireNonNull(ocorrencias);
    this.identidade = Objects.requireNonNull(identidade);
    this.contas = Objects.requireNonNull(contas);
    this.calendario = Objects.requireNonNull(calendario);
  }

  public String clienteAutenticado() {
    return Validate.notBlank(
        identidade
            .orElseThrow(
                () -> new IllegalStateException("Integração pendente: associação usuário/cliente"))
            .clienteAutenticado(),
        "Cliente autenticado obrigatório");
  }

  private IContaAgendamentoConsulta contas() {
    return contas.orElseThrow(
        () -> new IllegalStateException("Integração pendente: conta bancária"));
  }

  private ICalendarioBancario calendario() {
    return calendario.orElseThrow(
        () -> new IllegalStateException("Integração pendente: calendário bancário"));
  }

  public void validarProgramacaoDisponivel() {
    validarAutorizacao(Optional.empty(), AgendamentoAutorizacoes::getProgramar);
    clienteAutenticado();
    contas();
    calendario();
  }

  @Override
  public AgendamentoAutorizacoes criarAutorizacoes(Optional<AgendamentoIdentificador> id) {
    Objects.requireNonNull(id);
    boolean permitido =
        getSegurancaServico().possuiAutorizacao(Autorizacao.USUARIO.name())
            || getSegurancaServico().possuiAutorizacao(Autorizacao.ADMINISTRADOR.name());
    if (permitido && id.isPresent())
      exigirProprio(series.buscarPorIdentificador(id.orElseThrow()), clienteAutenticado());
    return new AgendamentoAutorizacoes(permitido);
  }

  public Agendamento programar(PedidoAgendamento pedido, Instant instante) {
    Objects.requireNonNull(pedido);
    Objects.requireNonNull(instante);

    validarAutorizacao(Optional.empty(), AgendamentoAutorizacoes::getProgramar);
    String cliente = clienteAutenticado();
    String assinatura = pedido.assinatura();

    if (series.existePorRequisicao(pedido.requisicao())) {
      var anterior = series.buscarPorRequisicao(pedido.requisicao());
      exigirProprio(anterior, cliente);
      Validate.validState(
          anterior.getAssinatura().equals(assinatura),
          "Requisição reutilizada com dados diferentes");
      return anterior;
    }

    var regra = pedido.regra();
    var pagamento = pedido.pagamento();
    var hoje = instante.atZone(OcorrenciaExecucao.FUSO).toLocalDate();
    var datas = regra.datas();
    var ajustadas = datas.stream().map(d -> regra.ajustar(d, hoje, calendario())).toList();
    contas().validarContaPropriaAtiva(cliente, pedido.conta());

    var salvo =
        series.incluir(
            new Agendamento(
                Optional.empty(),
                cliente,
                pedido.conta(),
                pedido.requisicao(),
                assinatura,
                regra,
                false));

    for (int i = 0; i < datas.size(); i++)
      ocorrencias.incluir(
          OcorrenciaExecucao.nova(
              salvo.getIdentificador().orElseThrow(),
              i + 1,
              datas.get(i),
              ajustadas.get(i),
              pagamento));

    return salvo;
  }

  public static void exigirProprio(Agendamento serie, String cliente) {
    Objects.requireNonNull(serie);
    Validate.notBlank(cliente, "Cliente obrigatório");
    if (!serie.getCliente().equals(cliente))
      throw new NoSuchElementException("Agendamento inexistente");
  }

  private Agendamento bloquearProprio(AgendamentoIdentificador id) {
    // Todas as mutações usam a mesma ordem: série antes da ocorrência.
    buscar(id);
    series.bloquear(id);
    return buscar(id);
  }

  private OcorrenciaExecucao bloquearOcorrencia(
      AgendamentoIdentificador serie, OcorrenciaExecucaoIdentificador id) {
    ocorrencias.bloquear(id);
    var o = ocorrencias.buscarPorIdentificador(id);
    if (!o.getAgendamento().equals(serie))
      throw new NoSuchElementException("Ocorrência inexistente");
    return o;
  }

  public void alterar(
      AgendamentoIdentificador serie,
      OcorrenciaExecucaoIdentificador id,
      DadosPagamento pagamento,
      LocalDate nominal,
      Instant instante) {
    Objects.requireNonNull(pagamento);
    Objects.requireNonNull(nominal);
    Objects.requireNonNull(instante);

    var s = bloquearProprio(serie);
    validarAutorizacao(Optional.of(serie), AgendamentoAutorizacoes::getAlterarOcorrencia);
    var o = bloquearOcorrencia(serie, id);
    var hoje = instante.atZone(OcorrenciaExecucao.FUSO).toLocalDate();
    var ajustada =
        nominal.equals(o.getNominal())
            ? o.getExecucao()
            : s.getRegra().ajustar(nominal, hoje, calendario());
    contas().validarContaPropriaAtiva(s.getCliente(), s.getConta());

    o.alterar(pagamento, nominal, ajustada, hoje);
    if (s.isEncerrado() && o.cancelavel(hoje)) o.cancelar(hoje);

    ocorrencias.alterar(o);
  }

  public void cancelar(
      AgendamentoIdentificador serie, OcorrenciaExecucaoIdentificador id, Instant instante) {
    Objects.requireNonNull(instante);
    validarAutorizacao(Optional.of(serie), AgendamentoAutorizacoes::getCancelarOcorrencia);
    bloquearProprio(serie);
    var o = bloquearOcorrencia(serie, id);
    o.cancelar(instante.atZone(OcorrenciaExecucao.FUSO).toLocalDate());
    ocorrencias.alterar(o);
  }

  public void encerrar(AgendamentoIdentificador id, Instant instante) {
    Objects.requireNonNull(instante);
    validarAutorizacao(Optional.of(id), AgendamentoAutorizacoes::getEncerrar);

    var s = bloquearProprio(id);
    var hoje = instante.atZone(OcorrenciaExecucao.FUSO).toLocalDate();

    for (var oid : ocorrencias.daSerie(id)) {
      var o = bloquearOcorrencia(id, oid);
      if (o.cancelavel(hoje)) {
        o.cancelar(hoje);
        ocorrencias.alterar(o);
      }
    }

    s.encerrar();
    series.alterar(s);
  }
}
