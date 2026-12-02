package br.com.cesbank.cesbank.ui.backend.chavespix.vinculochavepix;

import br.com.cesbank.cesbank.aplicacao.chavespix.vinculochavepix.*;
import br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix.*;
import dev.sauloaraujo.d5.framework.ui.*;
import java.time.Instant;
import java.util.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(Backend.PREFIXO + "chavespix/vinculo-chave-pix")
public class VinculoChavePixControlador {
  private final VinculoChavePixServico dominio;
  private final VinculoChavePixAplicacaoServico aplicacao;

  public VinculoChavePixControlador(
      VinculoChavePixServico dominio, VinculoChavePixAplicacaoServico aplicacao) {
    this.dominio = Objects.requireNonNull(dominio);
    this.aplicacao = Objects.requireNonNull(aplicacao);
  }

  @GetMapping("inclusao")
  public Inclusao inclusao(@RequestParam String conta) {
    var resumo = dominio.consultarConta(conta);
    return new Inclusao(
        conta,
        resumo,
        List.of(TipoChavePix.values()),
        List.of(MotivoOperacaoChavePix.values()));
  }

  @GetMapping("pesquisa")
  public Object pesquisa(
      @RequestParam String conta,
      @RequestParam Optional<String> situacao,
      @RequestParam(defaultValue = "0") int indicePagina,
      @RequestParam(defaultValue = "20") int tamanhoPagina) {
    var consulta =
        new VinculoChavePixConsulta(
            Optional.of(conta),
            Objects.requireNonNull(situacao),
            Optional.empty(),
            Optional.empty(),
            Optional.of(indicePagina),
            Optional.of(tamanhoPagina));
    return Map.of("resultado", aplicacao.pesquisar(consulta));
  }

  @GetMapping("{identificador}/visualizacao")
  public VinculoChavePix visualizacao(@PathVariable VinculoChavePixIdentificador identificador) {
    return dominio.buscar(identificador);
  }

  @PostMapping("cadastrar")
  public ResultadoRequisicaoChavePix cadastrar(@RequestBody PedidoCadastroChavePix pedido) {
    return dominio.cadastrar(pedido, Instant.now());
  }

  @PostMapping("{identificador}/confirmar")
  public void confirmar(
      @PathVariable VinculoChavePixIdentificador identificador,
      @RequestBody CodigoConfirmacao codigo) {
    dominio.confirmar(identificador, codigo.codigo(), Instant.now());
  }

  @PostMapping("{identificador}/reenviar")
  public void reenviar(@PathVariable VinculoChavePixIdentificador identificador) {
    dominio.reenviar(identificador);
  }

  @PostMapping("{identificador}/excluir")
  public ResultadoRequisicaoChavePix excluir(
      @PathVariable VinculoChavePixIdentificador identificador,
      @RequestBody PedidoExclusaoChavePix pedido) {
    return dominio.excluir(identificador, pedido, Instant.now());
  }

  @PostMapping("consultar-terceiro")
  public ResultadoConsultaChavePix consultarTerceiro(@RequestBody ChavePixEnvio envio) {
    return dominio.consultarTerceiro(new ChavePix(envio.tipo(), envio.valor()));
  }

  public record Inclusao(
      String conta,
      ResumoContaChavePix resumo,
      List<TipoChavePix> tipos,
      List<MotivoOperacaoChavePix> motivos) {
    public Inclusao {
      Objects.requireNonNull(conta);
      Objects.requireNonNull(resumo);
      tipos = List.copyOf(tipos);
      motivos = List.copyOf(motivos);
    }
  }

  public record CodigoConfirmacao(String codigo) {
    public CodigoConfirmacao {
      Objects.requireNonNull(codigo);
    }
  }

  public record ChavePixEnvio(TipoChavePix tipo, String valor) {
    public ChavePixEnvio {
      Objects.requireNonNull(tipo);
      Objects.requireNonNull(valor);
    }
  }
}
