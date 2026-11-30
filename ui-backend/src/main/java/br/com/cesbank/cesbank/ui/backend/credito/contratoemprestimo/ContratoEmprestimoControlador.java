package br.com.cesbank.cesbank.ui.backend.credito.contratoemprestimo;

import br.com.cesbank.cesbank.aplicacao.credito.contratoemprestimo.*;
import br.com.cesbank.cesbank.aplicacao.credito.contratoemprestimo.spi.*;
import br.com.cesbank.cesbank.dominio.credito.contratoemprestimo.*;
import br.com.cesbank.cesbank.dominio.credito.contratoemprestimo.spi.*;
import br.com.cesbank.cesbank.dominio.credito.propostacredito.*;
import br.com.cesbank.cesbank.dominio.credito.propostacredito.spi.*;
import dev.sauloaraujo.d5.framework.dominio.spi.ISegurancaServico;
import dev.sauloaraujo.d5.framework.ui.Backend;
import java.math.*;
import java.time.*;
import java.util.*;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(Backend.PREFIXO + "credito")
public class ContratoEmprestimoControlador {
  private final IPropostaCreditoRepositorio propostas;
  private final IContratoEmprestimoRepositorio contratos;
  private final IContratoEmprestimoAplicacaoRepositorio consultas;
  private final ObjectProvider<IOperacoesContaIntegracao> operacoes;
  private final ObjectProvider<IClienteCreditoConsulta> identidade;
  private final ObjectProvider<IDadosAnaliseCredito> dados;
  private final ISegurancaServico seguranca;

  public ContratoEmprestimoControlador(
      IPropostaCreditoRepositorio propostas,
      IContratoEmprestimoRepositorio contratos,
      IContratoEmprestimoAplicacaoRepositorio consultas,
      ObjectProvider<IOperacoesContaIntegracao> operacoes,
      ObjectProvider<IClienteCreditoConsulta> identidade,
      ObjectProvider<IDadosAnaliseCredito> dados,
      ISegurancaServico seguranca) {
    this.propostas = Objects.requireNonNull(propostas);
    this.contratos = Objects.requireNonNull(contratos);
    this.consultas = Objects.requireNonNull(consultas);
    this.operacoes = Objects.requireNonNull(operacoes);
    this.identidade = Objects.requireNonNull(identidade);
    this.dados = Objects.requireNonNull(dados);
    this.seguranca = Objects.requireNonNull(seguranca);
  }

  private static <T> T exigir(ObjectProvider<T> provedor, String nome) {
    var valor = provedor.getIfAvailable();
    if (valor == null) throw new IllegalStateException("Integração pendente: " + nome);
    return valor;
  }

  private ContratoEmprestimoAplicacaoServico servico() {
    return new ContratoEmprestimoAplicacaoServico(
        propostas,
        contratos,
        exigir(operacoes, "operações financeiras"),
        exigir(identidade, "associação usuário/cliente"),
        exigir(dados, "dados da análise de crédito"));
  }

  @PostMapping("proposta-credito/{identificador}/contratar")
  public Map<String, Object> contratar(
      @PathVariable PropostaCreditoIdentificador identificador,
      @RequestBody ContratoEmprestimoRecurso.Contratacao envio) {
    return ContratoEmprestimoRecurso.de(
        ContratoEmprestimoProjecao.de(
            servico().contratar(identificador, envio.conta(), envio.valorAceito(), Instant.now())));
  }

  @GetMapping("contrato-emprestimo/pesquisa")
  public Map<String, Object> pesquisar(@RequestParam(defaultValue = "0") int pagina) {
    var resultado =
        consultas.pesquisar(
            new IContratoEmprestimoAplicacaoRepositorio.Consulta(
                exigir(identidade, "associação usuário/cliente").clienteAutenticado(), pagina, 20));
    return Map.of(
        "contratos",
        resultado.getProjecoes().stream().map(ContratoEmprestimoRecurso::de).toList(),
        "total",
        resultado.getTotal());
  }

  @GetMapping("contrato-emprestimo/{identificador}/visualizacao")
  public Map<String, Object> visualizar(
      @PathVariable ContratoEmprestimoIdentificador identificador) {
    return ContratoEmprestimoRecurso.de(
        ContratoEmprestimoProjecao.de(
            ContratoEmprestimoAplicacaoServico.buscarProprio(
                contratos, exigir(identidade, "associação usuário/cliente"), identificador)));
  }

  @PostMapping("contrato-emprestimo/{identificador}/simular-quitacao")
  public Map<String, Object> simularQuitacao(
      @PathVariable ContratoEmprestimoIdentificador identificador,
      @RequestBody ContratoEmprestimoRecurso.Quitacao envio) {
    var c =
        ContratoEmprestimoAplicacaoServico.buscarProprio(
            contratos, exigir(identidade, "associação usuário/cliente"), identificador);
    return ContratoEmprestimoRecurso.de(
        c.simularQuitacao(
            envio.modalidade(),
            envio.valor(),
            Instant.now().atZone(ZoneId.of("America/Sao_Paulo")).toLocalDate()));
  }

  @PostMapping("contrato-emprestimo/{identificador}/cancelar")
  public Map<String, Object> cancelar(
      @PathVariable ContratoEmprestimoIdentificador identificador,
      @RequestBody ContratoEmprestimoRecurso.Cancelamento envio) {
    return ContratoEmprestimoRecurso.de(
        ContratoEmprestimoProjecao.de(
            ContratoEmprestimoAplicacaoServico.cancelar(
                contratos,
                exigir(identidade, "associação usuário/cliente"),
                identificador,
                envio.motivo(),
                Instant.now())));
  }

  @PostMapping("contrato-emprestimo/{identificador}/quitar")
  public Map<String, Object> quitar(
      @PathVariable ContratoEmprestimoIdentificador identificador,
      @RequestBody ContratoEmprestimoRecurso.Quitacao envio) {
    return ContratoEmprestimoRecurso.de(
        ContratoEmprestimoProjecao.de(
            servico()
                .quitar(
                    identificador,
                    envio.modalidade(),
                    envio.valor(),
                    envio.comando(),
                    envio
                        .valorEsperado()
                        .orElseThrow(
                            () ->
                                new IllegalArgumentException(
                                    "Valor da simulação de quitação obrigatório")),
                    Instant.now())));
  }

  /**
   * Acionamento restrito do caso de uso de cobrança; não adiciona configurações globais de
   * agendamento.
   */
  @PostMapping("contrato-emprestimo/processar-vencimentos")
  public Map<String, Integer> processarVencimentos() {
    if (!seguranca.possuiAutorizacao("ADMINISTRADOR"))
      throw new SecurityException("Cobrança exige operador autorizado");
    return Map.of(
        "processadas",
        new CobrancaParcelasServico(contratos, exigir(operacoes, "operações financeiras"))
            .processar(Instant.now()));
  }
}
