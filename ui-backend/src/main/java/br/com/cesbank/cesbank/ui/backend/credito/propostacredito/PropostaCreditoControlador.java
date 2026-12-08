package br.com.cesbank.cesbank.ui.backend.credito.propostacredito;

import br.com.cesbank.cesbank.aplicacao.credito.contratoemprestimo.spi.*;
import br.com.cesbank.cesbank.aplicacao.credito.propostacredito.*;
import br.com.cesbank.cesbank.dominio.credito.contratoemprestimo.spi.*;
import br.com.cesbank.cesbank.dominio.credito.propostacredito.*;
import br.com.cesbank.cesbank.dominio.credito.propostacredito.spi.*;
import dev.sauloaraujo.d5.framework.ui.Backend;
import java.time.*;
import java.util.*;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(Backend.PREFIXO + "credito/proposta-credito")
public class PropostaCreditoControlador {
  private final IPropostaCreditoRepositorio propostas;
  private final IContratoEmprestimoRepositorio contratos;
  private final ObjectProvider<IParametrosCredito> parametros;
  private final ObjectProvider<IDadosAnaliseCredito> dados;
  private final ObjectProvider<IClienteCreditoConsulta> identidade;

  public PropostaCreditoControlador(
      IPropostaCreditoRepositorio propostas,
      IContratoEmprestimoRepositorio contratos,
      ObjectProvider<IParametrosCredito> parametros,
      ObjectProvider<IDadosAnaliseCredito> dados,
      ObjectProvider<IClienteCreditoConsulta> identidade) {
    this.propostas = Objects.requireNonNull(propostas);
    this.contratos = Objects.requireNonNull(contratos);
    this.parametros = Objects.requireNonNull(parametros);
    this.dados = Objects.requireNonNull(dados);
    this.identidade = Objects.requireNonNull(identidade);
  }

  private static <T> T exigir(ObjectProvider<T> provedor, String nome) {
    var valor = provedor.getIfAvailable();
    if (valor == null) throw new IllegalStateException("Integração pendente: " + nome);
    return valor;
  }

  private Map<String, Object> recurso(PropostaCredito proposta) {
    var id = proposta.getIdentificador().orElseThrow().toString();
    return PropostaCreditoRecurso.de(
        PropostaCreditoProjecao.de(proposta),
        contratos.existePorProposta(id)
            ? Optional.of(contratos.buscarPorProposta(id))
            : Optional.empty());
  }

  @GetMapping("inclusao")
  public Map<String, Object> inclusao() {
    return PropostaCreditoRecurso.politica(
        exigir(parametros, "política de crédito")
            .vigente(exigir(identidade, "associação usuário/cliente").clienteAutenticado()));
  }

  @PostMapping("simular")
  public Map<String, Object> simular(@RequestBody PropostaCreditoRecurso.Simulacao envio) {
    return recurso(
        PropostaCreditoAplicacaoServico.simular(
            propostas,
            exigir(parametros, "política de crédito"),
            exigir(identidade, "associação usuário/cliente"),
            envio.valor(),
            envio.meses(),
            envio.primeiroVencimento(),
            Instant.now()));
  }

  @PostMapping("{identificador}/analisar")
  public Map<String, Object> analisar(@PathVariable PropostaCreditoIdentificador identificador) {
    return recurso(
        new PropostaCreditoAplicacaoServico(
                propostas,
                contratos,
                exigir(parametros, "política de crédito"),
                exigir(dados, "dados da análise de crédito"),
                exigir(identidade, "associação usuário/cliente"))
            .analisar(identificador, Instant.now()));
  }

  @GetMapping("{identificador}/visualizacao")
  public Map<String, Object> visualizar(@PathVariable PropostaCreditoIdentificador identificador) {
    return recurso(
        PropostaCreditoAplicacaoServico.buscarPropria(
            propostas, exigir(identidade, "associação usuário/cliente"), identificador));
  }
}
