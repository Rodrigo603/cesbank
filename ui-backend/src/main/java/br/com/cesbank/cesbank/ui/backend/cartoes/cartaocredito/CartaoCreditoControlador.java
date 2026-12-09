package br.com.cesbank.cesbank.ui.backend.cartoes.cartaocredito;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;

import br.com.cesbank.cesbank.aplicacao.cartoes.cartaocredito.CartaoCreditoAplicacaoServico;
import br.com.cesbank.cesbank.aplicacao.cartoes.cartaocredito.CartaoCreditoConsulta;
import br.com.cesbank.cesbank.aplicacao.cartoes.cartaocredito.CartaoCreditoProjecao;
import br.com.cesbank.cesbank.aplicacao.cartoes.cartaocredito.CartaoCreditoResumo;
import br.com.cesbank.cesbank.dominio.cartoes.autorizacaocompra.AutorizacaoCompra.Canal;
import br.com.cesbank.cesbank.dominio.cartoes.autorizacaocompra.AutorizacaoCompraIdentificador;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCreditoIdentificador;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCredito;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCreditoServico;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCredito.LimitesPorCanal;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.PoliticaCartao;
import br.com.cesbank.cesbank.dominio.cartoes.cartaovirtual.CartaoVirtualIdentificador;
import dev.sauloaraujo.d5.framework.dominio.spi.NaoAutorizadoExcecao;
import dev.sauloaraujo.d5.framework.dominio.impl.AgregadoAutorizacoes;
import dev.sauloaraujo.d5.framework.ui.AgregadoControladorAbstrato;
import dev.sauloaraujo.d5.framework.ui.Backend;
import dev.sauloaraujo.d5.framework.ui.IPesquisaRecurso;
import org.apache.commons.lang3.Validate;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping(Backend.PREFIXO + "cartoes/cartao-credito")
public class CartaoCreditoControlador extends AgregadoControladorAbstrato<
        CartaoCreditoIdentificador, CartaoCredito, AgregadoAutorizacoes<CartaoCredito>,
        CartaoCreditoResumo, CartaoCreditoConsulta> {
    public record Emissao(String conta) {}
    public record Ativacao(String senha) {
        @Override public String toString() { return "Ativacao[senha=***]"; }
    }
    public record Limites(String total, String presencial, String naoPresencial, String aproximacao) {}
    public record Compra(String valor, Canal canal, @Nullable String virtual, @Nullable String senha) {
        @Override public String toString() { return "Compra[senha=***]"; }
    }
    public record Virtual(String identificador) {}
    public record Confirmacao(String identificador, @Nullable String estabelecimento) {
        public Confirmacao(String identificador) {
            this(identificador, null);
        }
    }

    private final CartaoCreditoAplicacaoServico aplicacao;
    private final CartaoCreditoServico dominio;
    private final TitularCartaoAutenticado titular;

    public CartaoCreditoControlador(CartaoCreditoAplicacaoServico aplicacao, CartaoCreditoServico dominio,
            TitularCartaoAutenticado titular) {
        super(dominio, aplicacao);
        this.aplicacao = aplicacao;
        this.dominio = dominio;
        this.titular = titular;
    }

    @Override
    @GetMapping("inclusao")
    public Object inclusao() {
        throw new NaoAutorizadoExcecao("Use a análise de elegibilidade para emitir o cartão.");
    }

    @Override
    @GetMapping("pesquisa")
    public IPesquisaRecurso<CartaoCreditoResumo, CartaoCreditoConsulta> pesquisa(@ModelAttribute CartaoCreditoConsulta consulta) {
        return super.pesquisa(consulta.paraTitular(titular()));
    }

    @GetMapping(value = "pesquisa", params = {"!indicePagina", "!tamanhoPagina", "!ordenacao", "!descendente"})
    public CartaoCreditoAplicacaoServico.Painel pesquisar() {
        return aplicacao.painel(titular(), titular.exigir());
    }

    @GetMapping("{id}/visualizacao")
    public CartaoCreditoProjecao visualizar(@PathVariable CartaoCreditoIdentificador id) {
        return aplicacao.visualizar(titular(), id);
    }

    @GetMapping("analise")
    public PoliticaCartao.Decisao analisar(@RequestParam String conta) {
        titular();
        return aplicacao.analisar(titular.exigir(), conta);
    }

    @PostMapping("emitir")
    @ResponseStatus(HttpStatus.CREATED)
    public CartaoCreditoProjecao emitir(@RequestBody Emissao pedido) {
        return aplicacao.emitir(titular(), titular.exigir(), pedido.conta());
    }

    @PostMapping("{id}/ativar")
    public CartaoCreditoProjecao ativar(@PathVariable CartaoCreditoIdentificador id, @RequestBody Ativacao pedido) {
        return aplicacao.ativar(titular(), titular.exigir(), id, pedido.senha());
    }

    @PostMapping("{id}/bloquear")
    public CartaoCreditoProjecao bloquear(@PathVariable CartaoCreditoIdentificador id) {
        return situacao(id, CartaoCreditoAplicacaoServico.Acao.BLOQUEAR);
    }

    @PostMapping("{id}/desbloquear")
    public CartaoCreditoProjecao desbloquear(@PathVariable CartaoCreditoIdentificador id) {
        return situacao(id, CartaoCreditoAplicacaoServico.Acao.DESBLOQUEAR);
    }

    @PostMapping("{id}/cancelar")
    public CartaoCreditoProjecao cancelar(@PathVariable CartaoCreditoIdentificador id) {
        return situacao(id, CartaoCreditoAplicacaoServico.Acao.CANCELAR);
    }

    @PostMapping("{id}/configurar-limites")
    public CartaoCreditoProjecao limites(@PathVariable CartaoCreditoIdentificador id, @RequestBody Limites pedido) {
        return aplicacao.alterarLimites(titular(), titular.exigir(), id, monetario(pedido.total()),
                new LimitesPorCanal(monetario(pedido.presencial()), monetario(pedido.naoPresencial()),
                        monetario(pedido.aproximacao())));
    }

    @PostMapping("{id}/criar-virtual")
    public CartaoCreditoProjecao criarVirtual(@PathVariable CartaoCreditoIdentificador id) {
        return aplicacao.criarVirtual(titular(), id);
    }

    @PostMapping("{id}/descartar-virtual")
    public CartaoCreditoProjecao descartarVirtual(@PathVariable CartaoCreditoIdentificador id, @RequestBody Virtual pedido) {
        return aplicacao.descartarVirtual(titular(), id, new CartaoVirtualIdentificador(pedido.identificador()));
    }

    @PostMapping("{id}/autorizar-compra")
    public CartaoCreditoProjecao autorizarCompra(@PathVariable CartaoCreditoIdentificador id, @RequestBody Compra pedido) {
        return aplicacao.autorizar(titular(), id, monetario(pedido.valor()),
                Validate.notNull(pedido.canal(), "Escolha um canal."), Optional.ofNullable(pedido.virtual())
                        .filter(v -> !v.isBlank()).map(CartaoVirtualIdentificador::new),
                Optional.ofNullable(pedido.senha()));
    }

    @PostMapping("{id}/confirmar-compra")
    public CartaoCreditoProjecao confirmarCompra(@PathVariable CartaoCreditoIdentificador id, @RequestBody Confirmacao pedido) {
        var comprador = titular();
        var autorizacao = new AutorizacaoCompraIdentificador(pedido.identificador());
        var estabelecimento = pedido.estabelecimento();
        return estabelecimento == null
                ? aplicacao.confirmar(comprador, id, autorizacao)
                : aplicacao.confirmarAvista(comprador, id, autorizacao, estabelecimento);
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<Map<String, String>> estadoInvalido(IllegalStateException erro) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Map.of("mensagem", Optional.ofNullable(erro.getMessage()).orElse("Operação recusada.")));
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, String>> integracaoIndisponivel(ResponseStatusException erro) {
        return ResponseEntity.status(erro.getStatusCode())
                .body(Map.of("mensagem", Optional.ofNullable(erro.getReason()).orElse("Integração indisponível.")));
    }

    private CartaoCreditoProjecao situacao(CartaoCreditoIdentificador id, CartaoCreditoAplicacaoServico.Acao acao) {
        return aplicacao.mudarSituacao(titular(), id, acao);
    }

    private String titular() {
        if (!dominio.criarAutorizacoes(Optional.empty()).getBuscar()) {
            throw new NaoAutorizadoExcecao("Sem autorização para acessar cartões.");
        }
        return titular.usuario();
    }

    private static BigDecimal monetario(String valor) {
        Validate.matchesPattern(Validate.notNull(valor, "Informe o valor."), "[0-9]{1,15}(\\.[0-9]{1,2})?",
                "Use um valor em reais com até duas casas decimais.");
        return new BigDecimal(valor);
    }
}
