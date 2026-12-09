package br.com.cesbank.cesbank.ui.backend.identidadeacesso.dadoscliente;

import br.com.cesbank.cesbank.dominio.identidadeacesso.dadoscliente.*;
import dev.sauloaraujo.d5.framework.ui.Backend;
import java.time.LocalDate;
import java.util.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(Backend.PREFIXO + "identidadeacesso/dados-cliente")
public class DadosClienteControlador {
  private final DadosClienteServico dominio;
  public DadosClienteControlador(DadosClienteServico dominio) { this.dominio = Objects.requireNonNull(dominio); }

  private void exigirTitular(String cliente) {
    if (!Objects.requireNonNull(cliente).equals(dominio.clienteAutenticado()))
      throw new dev.sauloaraujo.d5.framework.dominio.spi.NaoAutorizadoExcecao("Dados de outro cliente");
  }

  @GetMapping("{cliente}")
  public Recurso consultar(@PathVariable String cliente) { exigirTitular(cliente); return Recurso.de(dominio.consultar(cliente)); }
  @GetMapping("me")
  public Recurso consultarAtual() { return consultar(dominio.clienteAutenticado()); }
  @PostMapping("{cliente}/senha")
  public Recurso senha(@PathVariable String cliente, @RequestBody SenhaRequisicao pedido) { exigirTitular(cliente); return Recurso.de(dominio.alterarSenha(cliente, pedido.senhaAtual(), pedido.novaSenha(), pedido.canal())); }
  @PostMapping("me/senha")
  public Recurso senhaAtual(@RequestBody SenhaRequisicao pedido) { return senha(dominio.clienteAutenticado(), pedido); }
  @PostMapping("{cliente}/contato")
  public Recurso contato(@PathVariable String cliente, @RequestBody ContatoRequisicao pedido) { exigirTitular(cliente); return Recurso.de(dominio.solicitarContato(cliente, pedido.tipo(), pedido.valor(), pedido.canal())); }
  @PostMapping("me/contato")
  public Recurso contatoAtual(@RequestBody ContatoRequisicao pedido) { return contato(dominio.clienteAutenticado(), pedido); }
  @PostMapping("{cliente}/contato/confirmacao")
  public Recurso confirmar(@PathVariable String cliente, @RequestBody CodigoRequisicao pedido) { exigirTitular(cliente); return Recurso.de(dominio.confirmarContato(cliente, pedido.codigo())); }
  @PostMapping("me/contato/confirmacao")
  public Recurso confirmarAtual(@RequestBody CodigoRequisicao pedido) { return confirmar(dominio.clienteAutenticado(), pedido); }
  @PostMapping("{cliente}/correcao")
  public void correcao(@PathVariable String cliente, @RequestBody CorrecaoRequisicao pedido) { exigirTitular(cliente); dominio.solicitarCorrecao(cliente, pedido.documentos()); }
  @PostMapping("me/correcao")
  public void correcaoAtual(@RequestBody CorrecaoRequisicao pedido) { correcao(dominio.clienteAutenticado(), pedido); }

  public record SenhaRequisicao(String senhaAtual, String novaSenha, String canal) { public SenhaRequisicao { Objects.requireNonNull(senhaAtual); Objects.requireNonNull(novaSenha); Objects.requireNonNull(canal); } }
  public record ContatoRequisicao(String tipo, String valor, String canal) { public ContatoRequisicao { Objects.requireNonNull(tipo); Objects.requireNonNull(valor); Objects.requireNonNull(canal); } }
  public record CodigoRequisicao(String codigo) { public CodigoRequisicao { Objects.requireNonNull(codigo); } }
  public record CorrecaoRequisicao(String documentos) { public CorrecaoRequisicao { Objects.requireNonNull(documentos); } }
  public record Recurso(String identificador, String cliente, String cpf, LocalDate nascimento, String nomeCivil, Optional<String> nomeSocial, Contato contato, List<RegistroAuditoria> auditoria) {
    static Recurso de(DadosCliente d) { return new Recurso(d.getIdentificador().map(Object::toString).orElse(""), d.getCliente(), d.getCpf(), d.getNascimento(), d.getNomeCivil(), d.getNomeSocial(), d.getContato(), d.getAuditoria()); }
  }
}
