package br.com.cesbank.cesbank.ui.backend.operacoesbancarias.limitesconta;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.ContaBancariaIdentificador;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.ContaBancariaServico;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.limitesconta.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.limitesconta.spi.IEmissaoSegundoFatorLimites;
import dev.sauloaraujo.d5.framework.ui.Backend;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(Backend.PREFIXO + "operacoesbancarias/limites-conta")
public class LimitesContaControlador {
  private final LimitesContaServico dominio;
  private final ContaBancariaServico contas;
  private final IEmissaoSegundoFatorLimites segundoFator;

  public LimitesContaControlador(LimitesContaServico dominio, ContaBancariaServico contas,
      IEmissaoSegundoFatorLimites segundoFator) {
    this.dominio = Objects.requireNonNull(dominio);
    this.contas = Objects.requireNonNull(contas);
    this.segundoFator = Objects.requireNonNull(segundoFator);
  }

  @GetMapping("{conta}/visualizacao")
  public Recurso visualizar(@PathVariable ContaBancariaIdentificador conta) {
    var cliente = new ClienteLimites(contas.clienteAutenticado());
    var limites = dominio.consultar(conta, cliente);
    return Recurso.de(limites);
  }

  @PostMapping("{conta}/solicitar")
  public Recurso solicitar(@PathVariable ContaBancariaIdentificador conta,
      @RequestBody ValoresLimites valores) {
    var cliente = new ClienteLimites(contas.clienteAutenticado());
    var instante = agora();
    var limites = dominio.solicitar(conta, cliente, valores, instante);
    segundoFator.emitir(cliente.identificador(), instante);
    return Recurso.de(limites);
  }

  @PostMapping("{identificador}/confirmar")
  public Recurso confirmar(@PathVariable LimitesContaIdentificador identificador,
      @RequestBody ConfirmacaoRequisicao requisicao) {
    return Recurso.de(dominio.confirmar(identificador, contas.clienteAutenticado(),
        requisicao.codigo(), agora()));
  }

  @GetMapping("{conta}/historico")
  public List<AlteracaoLimites> historico(@PathVariable ContaBancariaIdentificador conta,
      @RequestParam(defaultValue = "0") int indicePagina,
      @RequestParam(defaultValue = "20") int tamanhoPagina) {
    return dominio.historico(conta, new ClienteLimites(contas.clienteAutenticado()),
        indicePagina, tamanhoPagina);
  }

  private static LocalDateTime agora() {
    return LocalDateTime.now(ZoneId.of("America/Sao_Paulo"));
  }

  public record ConfirmacaoRequisicao(String codigo) {
    public ConfirmacaoRequisicao {
      Objects.requireNonNull(codigo);
    }
  }

  public record Recurso(String identificador, String conta, ValoresLimites valoresVigentes,
      List<AlteracaoLimites> alteracoes) {
    static Recurso de(LimitesConta agregado) {
      return new Recurso(agregado.getIdentificador().map(Object::toString).orElseThrow(),
          agregado.getConta().toString(), agregado.getValoresVigentes(), agregado.getAlteracoes());
    }
  }
}
