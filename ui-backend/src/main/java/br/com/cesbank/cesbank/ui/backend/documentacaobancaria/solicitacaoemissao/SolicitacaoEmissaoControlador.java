package br.com.cesbank.cesbank.ui.backend.documentacaobancaria.solicitacaoemissao;

import br.com.cesbank.cesbank.aplicacao.documentacaobancaria.solicitacaoemissao.*;
import br.com.cesbank.cesbank.dominio.documentacaobancaria.arquivogerado.FormatoArquivo;
import br.com.cesbank.cesbank.dominio.documentacaobancaria.solicitacaoemissao.*;
import dev.sauloaraujo.d5.framework.ui.*;
import java.time.*;
import java.util.*;
import org.apache.commons.lang3.Validate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(Backend.PREFIXO + "documentacaobancaria/solicitacao-emissao")
public class SolicitacaoEmissaoControlador
    extends AgregadoControladorAbstrato<
        SolicitacaoEmissaoIdentificador,
        SolicitacaoEmissao,
        SolicitacaoEmissaoAutorizacoes,
        SolicitacaoEmissaoProjecao,
        SolicitacaoEmissaoConsulta> {
  private final SolicitacaoEmissaoServico dominio;
  private final int prazoDias;

  public SolicitacaoEmissaoControlador(
      SolicitacaoEmissaoServico dominio,
      SolicitacaoEmissaoAplicacaoServico aplicacao,
      @Value("${cesbank.documentacao.prazo-dias:30}") int prazoDias) {
    super(dominio, aplicacao);
    this.dominio = Objects.requireNonNull(dominio);
    Validate.isTrue(prazoDias > 0, "Prazo positivo obrigatório");
    this.prazoDias = prazoDias;
  }

  @GetMapping("autorizacoes")
  public SolicitacaoEmissaoAutorizacoes autorizacoes() {
    return dominio.criarAutorizacoes(Optional.empty());
  }

  @Override
  @GetMapping("inclusao")
  public Object inclusao() {
    return Map.of(
        "tipos",
        dominio.tiposDisponiveis(),
        "naturezas",
        NaturezaLancamento.values(),
        "formatos",
        FormatoArquivo.values(),
        "hoje",
        LocalDate.now(PeriodoExtrato.FUSO),
        "prazoDias",
        prazoDias,
        "autorizacoes",
        dominio.criarAutorizacoes(Optional.empty()));
  }

  @PostMapping("visualizar-extrato")
  public Map<String, Object> visualizarExtrato(@RequestBody PedidoExtrato pedido) {
    var d = dominio.visualizarExtrato(pedido, Instant.now());
    return Map.of(
        "conta",
        d.conta(),
        "filtro",
        d.filtro().orElseThrow(),
        "emitidoEm",
        d.emitidoEm(),
        "lancamentos",
        d.lancamentos().stream().map(SolicitacaoEmissaoControlador::lancamento).toList());
  }

  private static Map<String, Object> lancamento(LancamentoDocumento l) {
    var r = new LinkedHashMap<String, Object>();
    r.put("identificador", l.identificador());
    r.put("instante", l.instante());
    r.put("tipo", l.tipo());
    r.put("natureza", l.natureza());
    r.put("descricao", l.descricao());
    r.put("situacao", l.situacao());
    r.put("valor", l.valor().toPlainString());
    r.put("contraparte", l.contraparte().orElse(null));
    r.put("autenticacao", l.autenticacao().orElse(null));
    return r;
  }

  @PostMapping("exportar")
  public Map<String, Object> exportar(@RequestBody PedidoExtrato pedido) {
    return recurso(dominio.exportar(pedido, Instant.now(), prazoDias));
  }

  @PostMapping("segunda-via")
  public Map<String, Object> segundaVia(@RequestBody PedidoSegundaVia pedido) {
    return recurso(dominio.segundaVia(pedido, Instant.now(), prazoDias));
  }

  @GetMapping("{identificador}/visualizacao")
  public Map<String, Object> visualizar(
      @PathVariable SolicitacaoEmissaoIdentificador identificador) {
    return recurso(dominio.buscar(identificador));
  }

  @GetMapping("{identificador}/arquivo")
  public ResponseEntity<Map<String, String>> arquivo(
      @PathVariable SolicitacaoEmissaoIdentificador identificador) {
    var agora = Instant.now();
    var s = dominio.buscar(identificador);
    var a = dominio.baixar(identificador, agora);
    return ResponseEntity.ok()
        .cacheControl(CacheControl.noStore())
        .body(
            Map.of(
                "nome",
                (s.getTipo() == TipoEmissao.EXTRATO ? "extrato-" : "segunda-via-")
                    + s.getProtocolo()
                    + "."
                    + a.getFormato().extensao(),
                "tipoConteudo",
                a.getFormato().tipoConteudo(),
                "conteudoBase64",
                Base64.getEncoder().encodeToString(a.copiarConteudo())));
  }

  private static Map<String, Object> recurso(SolicitacaoEmissao s) {
    var r = new LinkedHashMap<String, Object>();
    r.put("identificador", s.getIdentificador().orElseThrow().toString());
    r.put("protocolo", s.getProtocolo());
    r.put("conta", s.getConta());
    r.put("tipo", s.getTipo());
    r.put("formato", s.getFormato());
    r.put("filtro", s.getFiltro().orElse(null));
    r.put("transacao", s.getTransacao().orElse(null));
    r.put("solicitadoEm", s.getSolicitadoEm());
    r.put("expiraEm", s.getExpiraEm());
    r.put("situacao", s.getSituacao());
    r.put("falha", s.getFalha().orElse(null));
    r.put("disponivel", s.disponivel(Instant.now()));
    return r;
  }
}
