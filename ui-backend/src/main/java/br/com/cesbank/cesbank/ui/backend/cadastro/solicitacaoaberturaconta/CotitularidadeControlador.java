package br.com.cesbank.cesbank.ui.backend.cadastro.solicitacaoaberturaconta;

import br.com.cesbank.cesbank.aplicacao.cadastro.solicitacaoaberturaconta.*;
import br.com.cesbank.cesbank.aplicacao.cadastro.solicitacaoaberturaconta.spi.*;
import br.com.cesbank.cesbank.dominio.cadastro.cliente.*;
import br.com.cesbank.cesbank.dominio.cadastro.cliente.spi.IClienteRepositorio;
import br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta.*;
import br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta.spi.ISolicitacaoAberturaContaRepositorio;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.spi.IClienteOperacoesConsulta;
import dev.sauloaraujo.d5.framework.dominio.spi.ISegurancaServico;
import java.time.Instant;
import java.util.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("backend/cadastro/conta-conjunta")
public class CotitularidadeControlador {
  private final SolicitacaoAberturaContaControlador abertura;
  private final ISolicitacaoAberturaContaRepositorio solicitacoes;
  private final IClienteRepositorio clientes;
  private final IClienteOperacoesConsulta identidade;
  private final ISegurancaServico seguranca;
  private final IAprovacoesConjuntas aprovacoes;
  private final br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.spi
          .IContaBancariaRepositorio
      contas;

  public CotitularidadeControlador(
      SolicitacaoAberturaContaControlador abertura,
      ISolicitacaoAberturaContaRepositorio solicitacoes,
      IClienteRepositorio clientes,
      IClienteOperacoesConsulta identidade,
      ISegurancaServico seguranca,
      IAprovacoesConjuntas aprovacoes,
      br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.spi.IContaBancariaRepositorio
          contas) {
    this.contas = Objects.requireNonNull(contas);
    this.abertura = Objects.requireNonNull(abertura);
    this.solicitacoes = Objects.requireNonNull(solicitacoes);
    this.clientes = Objects.requireNonNull(clientes);
    this.identidade = Objects.requireNonNull(identidade);
    this.seguranca = Objects.requireNonNull(seguranca);
    this.aprovacoes = Objects.requireNonNull(aprovacoes);
  }

  public record Convite(
      String identificador,
      String requisicao,
      String subtipo,
      String situacao,
      String nomeSolicitante,
      Set<String> titulares,
      Set<String> aceites,
      String versaoTermos,
      String versaoPrivacidade,
      Optional<String> conta,
      Optional<String> descricaoConta) {}

  @GetMapping("pesquisa")
  @org.springframework.transaction.annotation.Transactional(readOnly = true)
  public Map<String, Object> pesquisar() {
    Cliente cliente;
    try {
      cliente =
          clientes.buscarPorIdentificador(
              new ClienteIdentificador(identidade.clienteAutenticado()));
    } catch (IllegalArgumentException | NoSuchElementException ausente) {
      return Map.of(
          "cliente",
          identidade.clienteAutenticado(),
          "convites",
          List.of(),
          "debitos",
          List.of(),
          "informacoes",
          abertura.informacoes());
    }
    var convites =
        solicitacoes.doTitular(cliente.getCpf().toString()).stream()
            .filter(SolicitacaoAberturaConta::conjunta)
            .filter(s ->
                s.getSituacao() == SituacaoSolicitacao.APROVADA
                    || s.getSituacao() == SituacaoSolicitacao.CONTA_CONFIRMADA)
            .map(s ->
                new Convite(
                    s.getIdentificador().orElseThrow().toString(),
                    s.getRequisicao(),
                    s.getSubtipoConta().name(),
                    s.getSituacao().name(),
                    s.criarCliente().nomeExibido(),
                    s.cpfsTitulares().stream()
                        .map(c ->
                            clientes
                                .buscarPorCpf(new Cpf(c))
                                .getIdentificador()
                                .orElseThrow()
                                .toString())
                        .collect(java.util.stream.Collectors.toUnmodifiableSet()),
                    s.getAceitesCotitulares().stream()
                        .map(AceiteCotitular::cliente)
                        .collect(java.util.stream.Collectors.toUnmodifiableSet()),
                    s.getAceite().versaoTermos(),
                    s.getAceite().versaoPrivacidade(),
                    s.getContaCriada(),
                    s.getContaCriada()
                        .map(id -> {
                          var dados =
                              contas
                                  .buscarPorIdentificador(
                                      new br.com.cesbank.cesbank.dominio.operacoesbancarias
                                          .contabancaria.ContaBancariaIdentificador(id))
                                  .getDadosBancarios();
                          return "Agência " + dados.agencia() + " · Conta " + dados.numero();
                        })))
            .toList();
    return Map.of(
        "cliente",
        cliente.getIdentificador().orElseThrow().toString(),
        "convites",
        convites,
        "debitos",
        aprovacoes.listar(cliente.getIdentificador().orElseThrow().toString()),
        "informacoes",
        abertura.informacoes());
  }

  public record Consentimento(
      boolean aceitouTermos,
      boolean aceitouPrivacidade,
      String versaoTermos,
      String versaoPrivacidade) {}

  @PostMapping("{id}/aceitar")
  public SolicitacaoAberturaContaProjecao aceitar(
      @PathVariable SolicitacaoAberturaContaIdentificador id,
      @RequestBody Consentimento consentimento) {
    org.apache.commons.lang3.Validate.isTrue(
        consentimento.aceitouTermos() && consentimento.aceitouPrivacidade(),
        "Confirme os termos e a privacidade");
    return SolicitacaoAberturaContaProjecao.de(
        abertura
            .servico()
            .aceitarConjunta(
                id,
                identidade.clienteAutenticado(),
                seguranca.getUsuario(),
                Instant.now(),
                consentimento.versaoTermos(),
                consentimento.versaoPrivacidade()));
  }

  @PostMapping("debito/{id}/aprovar")
  public void aprovar(@PathVariable String id) {
    aprovacoes.aprovar(id, identidade.clienteAutenticado(), seguranca.getUsuario(), Instant.now());
  }
}
