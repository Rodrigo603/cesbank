package br.com.cesbank.cesbank.ui.backend.cadastro.solicitacaoaberturaconta;

import br.com.cesbank.cesbank.aplicacao.cadastro.solicitacaoaberturaconta.*;
import br.com.cesbank.cesbank.aplicacao.cadastro.solicitacaoaberturaconta.spi.*;
import br.com.cesbank.cesbank.dominio.cadastro.cliente.*;
import br.com.cesbank.cesbank.dominio.cadastro.cliente.spi.*;
import br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta.*;
import br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta.spi.*;
import dev.sauloaraujo.d5.framework.ui.Backend;
import jakarta.servlet.http.HttpServletRequest;
import java.math.*;
import java.time.*;
import java.util.*;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(Backend.PREFIXO + "cadastro/solicitacao-abertura-conta")
public class SolicitacaoAberturaContaControlador {
  private final ClienteServico clientes;
  private final SolicitacaoAberturaContaServico solicitacoes;
  private final IClienteRepositorio rc;
  private final ISolicitacaoAberturaContaRepositorio rs;
  private final ObjectProvider<IReferenciasCadastrais> referencias;
  private final ObjectProvider<IValidacaoCadastral> validacao;
  private final ObjectProvider<IAberturaContaIntegracao> abertura;

  public SolicitacaoAberturaContaControlador(
      ClienteServico clientes,
      SolicitacaoAberturaContaServico solicitacoes,
      IClienteRepositorio rc,
      ISolicitacaoAberturaContaRepositorio rs,
      ObjectProvider<IReferenciasCadastrais> referencias,
      ObjectProvider<IValidacaoCadastral> validacao,
      ObjectProvider<IAberturaContaIntegracao> abertura) {
    this.clientes = Objects.requireNonNull(clientes);
    this.solicitacoes = Objects.requireNonNull(solicitacoes);
    this.rc = Objects.requireNonNull(rc);
    this.rs = Objects.requireNonNull(rs);
    this.referencias = Objects.requireNonNull(referencias);
    this.validacao = Objects.requireNonNull(validacao);
    this.abertura = Objects.requireNonNull(abertura);
  }

  private static <T> T exigir(ObjectProvider<T> provedor, String nome) {
    var valor = provedor.getIfAvailable();
    if (valor == null) throw new IllegalStateException("Integração pendente: " + nome);
    return valor;
  }

  @GetMapping("informacoes")
  public br.com.cesbank.cesbank.aplicacao.cadastro.solicitacaoaberturaconta.spi
          .IInformacoesAberturaContaConsulta.Informacoes
      informacoes() {
    var fonte = exigir(referencias, "referências cadastrais");
    if (fonte
        instanceof
        br.com.cesbank.cesbank.aplicacao.cadastro.solicitacaoaberturaconta.spi
                .IInformacoesAberturaContaConsulta
            consulta) return consulta.informacoes();
    throw new IllegalStateException(
        "Integração pendente: textos e capacidades da abertura de conta");
  }

  @GetMapping("inclusao")
  public IReferenciasCadastrais.Referencias inclusao() {
    return exigir(referencias, "referências cadastrais").vigentes();
  }

  @PostMapping("incluir")
  public SolicitacaoAberturaContaProjecao incluir(
      @RequestBody SolicitacaoAberturaContaRecurso.Envio envio, HttpServletRequest requisicao) {
    var instante = Instant.now().truncatedTo(java.time.temporal.ChronoUnit.MICROS);
    var referenciasVigentes = exigir(referencias, "referências cadastrais");
    var entrada =
        Objects.requireNonNull(envio)
            .paraDominio(instante, "web:" + requisicao.getRemoteAddr(), referenciasVigentes);
    var resultado = servico().incluir(entrada, instante);
    requisicao.getSession().setAttribute("abertura:" + resultado.getRequisicao(), Boolean.TRUE);
    return SolicitacaoAberturaContaProjecao.de(resultado);
  }

  SolicitacaoAberturaContaAplicacaoServico servico() {
    return new SolicitacaoAberturaContaAplicacaoServico(
        clientes,
        solicitacoes,
        rc,
        rs,
        exigir(referencias, "referências cadastrais"),
        exigir(validacao, "validação documental e restrições"),
        exigir(abertura, "criação de conta e limites iniciais"));
  }
}
