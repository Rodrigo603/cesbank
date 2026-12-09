package br.com.cesbank.cesbank.aplicacao.credito.contratoemprestimo;

import br.com.cesbank.cesbank.aplicacao.credito.contratoemprestimo.spi.*;
import br.com.cesbank.cesbank.dominio.credito.contratoemprestimo.*;
import br.com.cesbank.cesbank.dominio.credito.contratoemprestimo.spi.*;
import br.com.cesbank.cesbank.dominio.credito.propostacredito.*;
import br.com.cesbank.cesbank.dominio.credito.propostacredito.spi.*;
import java.math.*;
import java.time.*;
import java.util.*;
import org.apache.commons.lang3.Validate;

public final class ContratoEmprestimoAplicacaoServico {
  private final IPropostaCreditoRepositorio propostas;
  private final IContratoEmprestimoRepositorio contratos;
  private final IOperacoesContaIntegracao operacoes;
  private final IClienteCreditoConsulta identidade;
  private final IDadosAnaliseCredito dados;

  public ContratoEmprestimoAplicacaoServico(
      IPropostaCreditoRepositorio propostas,
      IContratoEmprestimoRepositorio contratos,
      IOperacoesContaIntegracao operacoes,
      IClienteCreditoConsulta identidade,
      IDadosAnaliseCredito dados) {
    this.propostas = Objects.requireNonNull(propostas);
    this.contratos = Objects.requireNonNull(contratos);
    this.operacoes = Objects.requireNonNull(operacoes);
    this.identidade = Objects.requireNonNull(identidade);
    this.dados = Objects.requireNonNull(dados);
  }

  public static ContratoEmprestimo buscarProprio(
      IContratoEmprestimoRepositorio repositorio,
      IClienteCreditoConsulta identidade,
      ContratoEmprestimoIdentificador id) {
    var c = Objects.requireNonNull(repositorio).buscarPorIdentificador(Objects.requireNonNull(id));
    if (!c.getCliente().equals(Objects.requireNonNull(identidade).clienteAutenticado()))
      throw new SecurityException("Contrato de outro cliente");
    return c;
  }

  public ContratoEmprestimo buscar(ContratoEmprestimoIdentificador id) {
    return buscarProprio(contratos, identidade, id);
  }

  public static ContratoEmprestimo cancelar(
      IContratoEmprestimoRepositorio repositorio,
      IClienteCreditoConsulta identidade,
      ContratoEmprestimoIdentificador id,
      String motivo,
      Instant instante) {
    buscarProprio(repositorio, identidade, id);
    repositorio.bloquear(id);
    var c = buscarProprio(repositorio, identidade, id);
    c.cancelar(motivo, instante);
    repositorio.alterar(c);
    return c;
  }

  public ContratoEmprestimo contratar(
      PropostaCreditoIdentificador id, String conta, BigDecimal valorAceito, Instant instante) {
    Objects.requireNonNull(id);
    Validate.notBlank(conta, "Conta obrigatória");
    Objects.requireNonNull(valorAceito);
    Objects.requireNonNull(instante);
    var cliente = identidade.clienteAutenticado();
    var p = propostas.buscarPorIdentificador(id);
    if (!p.getCliente().equals(cliente)) throw new SecurityException("Proposta de outro cliente");
    propostas.bloquearCliente(cliente);
    p = propostas.buscarPorIdentificador(id);
    Optional<ContratoEmprestimo> contratoAprovado = Optional.empty();
    if (contratos.existePorProposta(id.toString())) {
      var c = contratos.buscarPorProposta(id.toString());
      var contratoId = c.getIdentificador().orElseThrow();
      contratos.bloquear(contratoId);
      c = contratos.buscarPorIdentificador(contratoId);
      Validate.validState(
          c.getSituacao() != SituacaoContrato.CANCELADO
              && c.getSituacao() != SituacaoContrato.RECUSADO,
          "Contrato cancelado ou recusado não permite liberação");
      if (Set.of(SituacaoContrato.ATIVO, SituacaoContrato.EM_ATRASO, SituacaoContrato.LIQUIDADO)
          .contains(c.getSituacao())) {
        Validate.isTrue(
            c.getConta().equals(conta) && c.getCondicoes().valor().compareTo(valorAceito) == 0,
            "Contratação repetida com dados diferentes");
        return c;
      }
      Validate.validState(
          c.getSituacao() == SituacaoContrato.APROVADO, "Contrato ainda não aprovado");
      contratoAprovado = Optional.of(c);
    }
    p.validarContratacao(instante);
    var analise = dados.consultar(cliente);
    p.validarElegibilidade(
        analise.rendaMensal(),
        ContratoEmprestimo.comprometimentoMensal(contratos.ativosDoCliente(cliente)),
        analise.mediaMovimentacao(),
        !analise.restricoes().isEmpty());
    Validate.isTrue(
        p.getCondicoes()
            .contratacao()
            .equals(instante.atZone(ZoneId.of("America/Sao_Paulo")).toLocalDate()),
        "Refaça a simulação após a mudança da data");
    Validate.isTrue(
        p.getCondicoes().valor().compareTo(valorAceito) == 0,
        "Confirme explicitamente o valor da oferta atual");
    var destino = operacoes.consultarConta(conta);
    p.validarConta(
        destino.titulares().contains(cliente), destino.mesmaInstituicao(), destino.ativa());
    Validate.isTrue(
        destino.identificador().equals(conta), "Conta retornada é diferente da solicitada");
    var c =
        contratoAprovado.isPresent()
            ? contratoAprovado.orElseThrow()
            : contratos.incluir(
                ContratoEmprestimo.novo(
                    cliente, id.toString(), conta, p.getCondicoes(), p.getPolitica(), instante));
    c.vincularConta(conta);
    var liquido = p.getCondicoes().valorLiquido();
    var resultado = operacoes.creditar(conta, liquido, "emprestimo:" + id);
    Validate.validState(
        resultado.situacao().equals("EFETIVADO"), "Liberação financeira não confirmada");
    c.ativar(resultado.operacao(), instante);
    contratos.alterar(c);
    p.vincularContrato(c.getIdentificador().orElseThrow().toString(), instante);
    propostas.alterar(p);
    return c;
  }

  public QuitacaoAntecipada simularQuitacao(
      ContratoEmprestimoIdentificador id,
      ModalidadeQuitacao modalidade,
      BigDecimal valor,
      Instant instante) {
    return buscar(id)
        .simularQuitacao(
            modalidade, valor, instante.atZone(ZoneId.of("America/Sao_Paulo")).toLocalDate());
  }

  public ContratoEmprestimo quitar(
      ContratoEmprestimoIdentificador id,
      ModalidadeQuitacao modalidade,
      BigDecimal valor,
      String comando,
      BigDecimal valorEsperado,
      Instant instante) {
    final var referenciaComando = ContratoEmprestimo.normalizarComando(comando);

    Validate.isTrue(UUID.fromString(referenciaComando).version() == 4, "Comando deve ser UUID v4");
    var c = buscar(id);
    propostas.bloquearCliente(c.getCliente());
    contratos.bloquear(id);
    c = buscar(id);
    if (c.getComandosProcessados().contains(referenciaComando)) return c;
    var q =
        c.simularQuitacao(
            modalidade, valor, instante.atZone(ZoneId.of("America/Sao_Paulo")).toLocalDate());
    Validate.isTrue(
        q.valorPagar().compareTo(Objects.requireNonNull(valorEsperado)) == 0,
        "Simulação de quitação desatualizada; simule novamente");
    new QuitacaoContratoEmprestimo(contratos, operacoes, id, q, referenciaComando)
        .executar(c, instante);
    return c;
  }
}
