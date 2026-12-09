package br.com.cesbank.cesbank.aplicacao.cadastro.solicitacaoaberturaconta;

import br.com.cesbank.cesbank.aplicacao.cadastro.solicitacaoaberturaconta.spi.*;
import br.com.cesbank.cesbank.dominio.cadastro.cliente.*;
import br.com.cesbank.cesbank.dominio.cadastro.cliente.spi.*;
import br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta.*;
import br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta.spi.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

public final class SolicitacaoAberturaContaAplicacaoServico {
  private final ClienteServico clientes;
  private final SolicitacaoAberturaContaServico solicitacoes;
  private final IClienteRepositorio rc;
  private final ISolicitacaoAberturaContaRepositorio rs;
  private final IReferenciasCadastrais referencias;
  private final IValidacaoCadastral validacao;
  private final IAberturaContaIntegracao abertura;

  public SolicitacaoAberturaContaAplicacaoServico(
      ClienteServico clientes,
      SolicitacaoAberturaContaServico solicitacoes,
      IClienteRepositorio rc,
      ISolicitacaoAberturaContaRepositorio rs,
      IReferenciasCadastrais referencias,
      IValidacaoCadastral validacao,
      IAberturaContaIntegracao abertura) {
    this.clientes = Objects.requireNonNull(clientes);
    this.solicitacoes = Objects.requireNonNull(solicitacoes);
    this.rc = Objects.requireNonNull(rc);
    this.rs = Objects.requireNonNull(rs);
    this.referencias = Objects.requireNonNull(referencias);
    this.validacao = Objects.requireNonNull(validacao);
    this.abertura = Objects.requireNonNull(abertura);
  }

  public SolicitacaoAberturaConta incluir(SolicitacaoAberturaConta entrada, Instant instante) {
    Objects.requireNonNull(entrada);
    Objects.requireNonNull(instante);
    if (rs.existePorRequisicao(entrada.getRequisicao())) {
      var anterior = rs.buscarPorRequisicao(entrada.getRequisicao());
      org.apache.commons.lang3.Validate.isTrue(
          anterior.mesmaEntrada(entrada), "Requisição repetida com dados diferentes");
      return anterior;
    }
    if (entrada.conjunta()) {
      org.apache.commons.lang3.Validate.isTrue(
          !entrada.getCpfsCotitulares().isEmpty(), "Informe ao menos um cotitular");
      for (var cpf : entrada.getCpfsCotitulares()) rc.buscarPorCpf(new Cpf(cpf));
    }
    var s = solicitacoes.incluir(entrada);
    if (validacao.aguardaAnalise(s.criarCliente().getCpf(), s.getDocumentos())) return s;
    return concluir(s, instante);
  }

  public SolicitacaoAberturaConta analisar(
      SolicitacaoAberturaContaIdentificador id, Instant instante) {
    var s = rs.buscarPorIdentificador(Objects.requireNonNull(id));
    org.apache.commons.lang3.Validate.validState(
        s.getSituacao() == SituacaoSolicitacao.EM_ANALISE, "Solicitação encerrada");
    return concluir(s, Objects.requireNonNull(instante));
  }

  private SolicitacaoAberturaConta concluir(SolicitacaoAberturaConta s, Instant instante) {
    var decisao =
        solicitacoes.analisar(
            s,
            referencias,
            validacao,
            rc.existePorCpf(s.criarCliente().getCpf(), Optional.empty()),
            instante);
    rs.alterar(s);
    if (!decisao.aprovada()) return s;
    var cliente = clientes.incluir(s.criarCliente());
    if (s.conjunta()) return s;
    criarConta(s, cliente);
    return s;
  }

  public SolicitacaoAberturaConta aceitarConjunta(
      SolicitacaoAberturaContaIdentificador id,
      String clienteId,
      String usuario,
      Instant instante,
      String versaoTermos,
      String versaoPrivacidade) {
    rs.bloquear(Objects.requireNonNull(id));
    var s = rs.buscarPorIdentificador(id);
    Cliente cliente;
    try {
      cliente = rc.buscarPorIdentificador(new ClienteIdentificador(clienteId));
    } catch (IllegalArgumentException | NoSuchElementException ausente) {
      throw new SecurityException("Solicitação não pertence ao titular");
    }
    s.aceitarCotitular(
        new AceiteCotitular(
            cliente.getCpf().toString(),
            clienteId,
            usuario,
            instante,
            versaoTermos,
            versaoPrivacidade));
    if (s.getSituacao() != SituacaoSolicitacao.CONTA_CONFIRMADA && s.todosAceitaram())
      criarConta(s, rc.buscarPorCpf(s.criarCliente().getCpf()));
    rs.alterar(s);
    return s;
  }

  private void criarConta(SolicitacaoAberturaConta s, Cliente cliente) {
    var ids = new ArrayList<String>();
    ids.add(cliente.getIdentificador().orElseThrow().toString());
    for (var cpf : s.getCpfsCotitulares())
      ids.add(rc.buscarPorCpf(new Cpf(cpf)).getIdentificador().orElseThrow().toString());
    var limites = referencias.limitesPara(cliente.getQualificacao());
    var conta =
        abertura.abrir(
            new IAberturaContaIntegracao.Pedido(
                s.getRequisicao(),
                cliente.getIdentificador().orElseThrow().toString(),
                s.getTipoConta(),
                s.getSubtipoConta(),
                cliente.getQualificacao(),
                limites,
                BigDecimal.ZERO,
                ids));
    s.confirmarConta(conta);
    rs.alterar(s);
  }
}
