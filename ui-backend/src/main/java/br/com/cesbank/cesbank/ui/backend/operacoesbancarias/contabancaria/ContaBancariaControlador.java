package br.com.cesbank.cesbank.ui.backend.operacoesbancarias.contabancaria;

import br.com.cesbank.cesbank.aplicacao.operacoesbancarias.contabancaria.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.*;
import dev.sauloaraujo.d5.framework.ui.*;
import java.util.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(Backend.PREFIXO + "operacoesbancarias/conta-bancaria")
public class ContaBancariaControlador
    extends AgregadoControladorAbstrato<
        ContaBancariaIdentificador,
        ContaBancaria,
        ContaBancariaAutorizacoes,
        ContaBancariaProjecao,
        ContaBancariaConsulta> {
  private final ContaBancariaServico dominio;

  public ContaBancariaControlador(
      ContaBancariaServico dominio, ContaBancariaAplicacaoServico aplicacao) {
    super(dominio, aplicacao);
    this.dominio = Objects.requireNonNull(dominio);
  }

  @GetMapping("tetos")
  public Map<String, String> tetos() {
    var tetos = dominio.tetos();
    return Map.of(
        "diario", tetos.diario().formatado(),
        "porTransacao", tetos.porTransacao().formatado(),
        "noturno", tetos.noturno().formatado());
  }

  @PostMapping("{identificador}/configurar-limites")
  public void configurarLimites(
      @PathVariable ContaBancariaIdentificador identificador,
      @RequestBody LimitesTransferencia limites) {
    dominio.configurarLimites(identificador, limites);
  }
}
