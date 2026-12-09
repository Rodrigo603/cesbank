package br.com.cesbank.cesbank.ui.backend.cadastro.solicitacaoaberturaconta;

import br.com.cesbank.cesbank.aplicacao.cadastro.solicitacaoaberturaconta.SolicitacaoAberturaContaProjecao;
import br.com.cesbank.cesbank.aplicacao.cadastro.solicitacaoaberturaconta.spi.*;
import br.com.cesbank.cesbank.dominio.cadastro.cliente.spi.IClienteRepositorio;
import br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta.*;
import br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta.spi.ISolicitacaoAberturaContaRepositorio;
import dev.sauloaraujo.d5.framework.dominio.spi.ISegurancaServico;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.util.*;
import org.apache.commons.lang3.Validate;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("backend/cadastro/solicitacao-abertura-conta")
public class RevisaoCadastroControlador {
  private final SolicitacaoAberturaContaControlador abertura;
  private final ISolicitacaoAberturaContaRepositorio solicitacoes;
  private final IClienteRepositorio clientes;
  private final ObjectProvider<IRevisaoCadastro> revisao;
  private final ObjectProvider<IAcessoCadastro> acesso;
  private final ISegurancaServico seguranca;

  public RevisaoCadastroControlador(
      SolicitacaoAberturaContaControlador abertura,
      ISolicitacaoAberturaContaRepositorio solicitacoes,
      IClienteRepositorio clientes,
      ObjectProvider<IRevisaoCadastro> revisao,
      ObjectProvider<IAcessoCadastro> acesso,
      ISegurancaServico seguranca) {
    this.abertura = Objects.requireNonNull(abertura);
    this.solicitacoes = Objects.requireNonNull(solicitacoes);
    this.clientes = Objects.requireNonNull(clientes);
    this.revisao = Objects.requireNonNull(revisao);
    this.acesso = Objects.requireNonNull(acesso);
    this.seguranca = Objects.requireNonNull(seguranca);
  }

  private void exigirAdministrador() {
    if (!seguranca.possuiAutorizacao("ADMINISTRADOR"))
      throw new SecurityException("Revisão exclusiva do administrador");
  }

  private IRevisaoCadastro revisao() {
    var fonte = revisao.getIfAvailable();
    if (fonte == null) throw new IllegalStateException("Integração pendente: revisão cadastral");
    return fonte;
  }

  @GetMapping("revisao")
  public List<IRevisaoCadastro.Pendente> pendentes() {
    exigirAdministrador();
    return revisao().pendentes();
  }

  public record Decisao(
      boolean documentosCompativeis, List<String> restricoes, String justificativa) {}

  @PostMapping("{id}/revisar")
  public SolicitacaoAberturaContaProjecao revisar(
      @PathVariable SolicitacaoAberturaContaIdentificador id, @RequestBody Decisao decisao) {
    exigirAdministrador();
    Objects.requireNonNull(decisao);
    var agora = Instant.now();
    revisao()
        .registrar(
            id,
            decisao.documentosCompativeis(),
            decisao.restricoes(),
            decisao.justificativa(),
            seguranca.getUsuario(),
            agora);
    return SolicitacaoAberturaContaProjecao.de(abertura.servico().analisar(id, agora));
  }

  private SolicitacaoAberturaConta propria(String requisicao, HttpServletRequest pedido) {
    var uuid = UUID.fromString(Objects.requireNonNull(requisicao)).toString();
    var sessao = pedido.getSession(false);
    if (sessao == null || !Boolean.TRUE.equals(sessao.getAttribute("abertura:" + uuid)))
      throw new SecurityException("Solicitação não pertence a esta sessão");
    return solicitacoes.buscarPorRequisicao(uuid);
  }

  @GetMapping("{requisicao}/acompanhamento")
  public SolicitacaoAberturaContaProjecao acompanhar(
      @PathVariable String requisicao, HttpServletRequest pedido) {
    return SolicitacaoAberturaContaProjecao.de(propria(requisicao, pedido));
  }

  public record Credenciais(String login, String senha) {}

  @PostMapping("{requisicao}/ativar-acesso")
  public void ativar(
      @PathVariable String requisicao,
      @RequestBody Credenciais credenciais,
      HttpServletRequest pedido) {
    var s = propria(requisicao, pedido);
    Validate.validState(
        s.getSituacao() == SituacaoSolicitacao.CONTA_CONFIRMADA
            || (s.conjunta() && s.getSituacao() == SituacaoSolicitacao.APROVADA),
        "Aguarde a aprovação e a criação da conta");
    var fonte = acesso.getIfAvailable();
    if (fonte == null)
      throw new IllegalStateException("Integração pendente: criação de credenciais");
    fonte.criar(
        clientes.buscarPorCpf(s.criarCliente().getCpf()).getIdentificador().orElseThrow(),
        credenciais.login(),
        credenciais.senha());
  }
}
