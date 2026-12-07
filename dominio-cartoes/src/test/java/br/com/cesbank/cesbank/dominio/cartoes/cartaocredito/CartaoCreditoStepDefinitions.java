package br.com.cesbank.cesbank.dominio.cartoes.cartaocredito;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.*;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import br.com.cesbank.cesbank.dominio.cartoes.autorizacaocompra.AutorizacaoCompra;
import br.com.cesbank.cesbank.dominio.cartoes.autorizacaocompra.AutorizacaoCompra.Canal;
import br.com.cesbank.cesbank.dominio.cartoes.autorizacaocompra.AutorizacaoCompraIdentificador;
import br.com.cesbank.cesbank.dominio.cartoes.autorizacaocompra.spi.IAutorizacaoCompraRepositorio;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCredito.LimitesPorCanal;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.spi.*;
import br.com.cesbank.cesbank.dominio.cartoes.cartaovirtual.CartaoVirtual;
import br.com.cesbank.cesbank.dominio.cartoes.cartaovirtual.CartaoVirtualIdentificador;
import br.com.cesbank.cesbank.dominio.cartoes.cartaovirtual.spi.ICartaoVirtualRepositorio;
import dev.sauloaraujo.d5.framework.dominio.spi.ISegurancaServico;
import io.cucumber.java.pt.*;

public class CartaoCreditoStepDefinitions {
    private static final ZonedDateTime AGORA = ZonedDateTime.parse("2026-12-01T10:00:00-03:00[America/Fortaleza]");
    private static final String TITULAR = "1";
    private static final String CONTA = "2";
    private final ICartaoCreditoRepositorio cartoes = mock(ICartaoCreditoRepositorio.class);
    private final IAutorizacaoCompraRepositorio compras = mock(IAutorizacaoCompraRepositorio.class);
    private final IPerfilCartaoConsulta perfis = mock(IPerfilCartaoConsulta.class);
    private final ISenhaCartao senhas = mock(ISenhaCartao.class);
    private final IFaturaCartaoConsulta faturas = mock(IFaturaCartaoConsulta.class);
    private final CartaoCreditoServico servico = new CartaoCreditoServico(mock(ISegurancaServico.class),
            cartoes, mock(ICartaoVirtualRepositorio.class), compras, perfis, senhas, Optional.of(faturas));
    private PoliticaCartao.Perfil perfil;
    private PoliticaCartao.Decisao decisao;
    private CartaoCredito cartao;
    private CartaoVirtual virtual;
    private AutorizacaoCompra autorizacao;
    private Runnable operacao;
    private YearMonth validadeOriginal;

    @Dado("um perfil com {int} dias de relacionamento e movimentação elegível")
    public void perfil(int dias) {
        perfil = new PoliticaCartao.Perfil(AGORA.toLocalDate().minusDays(dias), LocalDate.of(1999, 4, 12),
                "Estudante", dinheiro("3000.00"), dinheiro("1500.00"), dinheiro("700.00"), dinheiro("900.00"));
        when(perfis.consultar(TITULAR, CONTA, AGORA)).thenReturn(perfil);
    }

    @Quando("a elegibilidade é analisada")
    public void analisar() { decisao = servico.analisar(TITULAR, CONTA, AGORA); }

    @Então("a análise é recusada")
    public void recusaAnalise() { assertFalse(decisao.aprovada()); }

    @Então("o limite aprovado é {string} e o critério é registrado")
    public void limiteAprovado(String esperado) {
        assertTrue(decisao.aprovada());
        assertEquals(dinheiro(esperado), decisao.limite());
        assertTrue(decisao.criterio().contains("saldo médio"));
    }

    @Dado("um titular elegível com um cartão físico emitido")
    public void titularComCartao() {
        novoCartao();
        when(cartoes.existeNaoCanceladoNaConta(CONTA)).thenReturn(true);
    }

    @Quando("o titular solicita outro cartão para a mesma conta")
    public void emitirOutro() { operacao = () -> servico.emitir(TITULAR, TITULAR, CONTA, AGORA); }

    @Então("o segundo cartão é recusado")
    public void segundoCartaoRecusado() {
        assertThrows(IllegalStateException.class, operacao::run);
        verify(cartoes, never()).incluir(any());
    }

    @Dado("um cartão físico recém-emitido")
    public void novoCartao() {
        perfil(30);
        cartao = criar(dinheiro("500.00"), YearMonth.from(AGORA).plusMonths(2));
    }

    @Quando("o titular ativa com uma senha válida")
    public void ativar() { servico.ativar(cartao, TITULAR, "3816", AGORA); }

    @Então("o cartão fica ativo")
    public void ativo() {
        assertEquals(CartaoCredito.Situacao.ATIVO, cartao.getSituacao());
        verify(senhas).definir(cartao.getIdentificador().orElseThrow(), "3816");
    }

    @Quando("o titular tenta ativar com a senha {string}")
    public void ativarComSenha(String senha) { operacao = () -> servico.ativar(cartao, TITULAR, senha, AGORA); }

    @Então("a senha é recusada e o cartão continua inativo")
    public void continuaInativo() {
        assertThrows(IllegalArgumentException.class, operacao::run);
        assertEquals(CartaoCredito.Situacao.INATIVO, cartao.getSituacao());
        verifyNoInteractions(senhas);
    }

    @Dado("um cartão ativo com limite de {string}")
    public void cartaoAtivo(String limite) {
        cartao = criar(dinheiro(limite), YearMonth.from(AGORA).plusMonths(2));
        cartao.ativar();
    }

    @Dado("um cartão ativo e um cartão virtual")
    public void cartaoComVirtual() {
        cartaoAtivo("500.00");
        virtual = cartao.criarVirtual(new CartaoVirtualIdentificador(UUID.randomUUID().toString()), "9999990000000000001");
    }

    @Quando("o titular tenta autorizar uma compra presencial com o virtual")
    public void presencialComVirtual() {
        operacao = () -> autorizar("10.00", Canal.PRESENCIAL, Optional.of(virtual));
    }

    @Quando("o titular tenta autorizar {string} por aproximação sem senha")
    public void aproximacao(String valor) { operacao = () -> autorizar(valor, Canal.APROXIMACAO, Optional.empty()); }

    @Então("a compra é recusada")
    public void recusarCompra() {
        assertThrows(RuntimeException.class, operacao::run);
    }

    @Quando("o titular configura um limite de canal de {string}")
    public void limiteCanal(String limite) {
        operacao = () -> cartao.configurarLimitesPorCanal(canais(dinheiro(limite)));
    }

    @Então("o limite de canal é recusado")
    public void limiteCanalRecusado() { assertThrows(IllegalArgumentException.class, operacao::run); }

    @Quando("uma compra de {string} é reservada")
    public void reservar(String valor) { autorizacao = autorizar(valor, Canal.PRESENCIAL, Optional.empty()); }

    @Então("ficam disponíveis {string} durante a reserva e {string} após o vencimento")
    public void reservaVencida(String antes, String depois) {
        var reserva = List.of(autorizacao);
        assertEquals(dinheiro(antes), cartao.calcularLimiteDisponivel(AGORA.toInstant(), BigDecimal.ZERO, reserva));
        assertEquals(dinheiro(depois), cartao.calcularLimiteDisponivel(autorizacao.getExpiraEm(), BigDecimal.ZERO, reserva));
        assertThrows(IllegalStateException.class, () -> autorizacao.confirmar(autorizacao.getExpiraEm()));
    }

    @Quando("o cartão é cancelado")
    public void cancelar() { cartao.cancelar(); }

    @Então("a compra existente ainda pode ser confirmada e novas compras são recusadas")
    public void confirmarAposCancelamento() {
        autorizacao.confirmar(AGORA.plusMinutes(1).toInstant());
        assertEquals(AutorizacaoCompra.Situacao.CONFIRMADA, autorizacao.getSituacao());
        assertThrows(IllegalStateException.class, () -> autorizar("1.00", Canal.PRESENCIAL, Optional.empty()));
    }

    @Então("uma redução para {string} é recusada")
    public void reduzir(String novo) {
        assertThrows(IllegalStateException.class, () -> cartao.aplicarLimiteAprovado(
                dinheiro(novo), canais(dinheiro(novo)), AGORA.toInstant(), BigDecimal.ZERO, List.of(autorizacao)));
    }

    @Dado("um cartão ativo perto do vencimento")
    public void pertoDeVencer() {
        validadeOriginal = YearMonth.from(AGORA).plusMonths(1);
        cartao = criar(dinheiro("500.00"), validadeOriginal);
        cartao.ativar();
        when(cartoes.bloquear(cartao.getIdentificador().orElseThrow())).thenReturn(cartao);
    }

    @Quando("há fatura em atraso")
    public void atrasada() {
        var id = cartao.getIdentificador().orElseThrow();
        when(faturas.consultar(id)).thenReturn(Optional.of(new IFaturaCartaoConsulta.Posicao(BigDecimal.ZERO, true)));
        servico.renovarSeDevido(id, YearMonth.from(AGORA));
    }

    @Então("a validade permanece igual")
    public void mesmaValidade() {
        assertEquals(validadeOriginal, cartao.getValidade());
        verify(cartoes, never()).alterar(any());
    }

    @Dado("a fatura bloqueou o cartão")
    public void bloqueadoPelaFatura() {
        cartao.bloquear();
        when(faturas.bloqueadoPorFatura(cartao.getIdentificador().orElseThrow())).thenReturn(true);
    }

    @Quando("o titular tenta desbloquear manualmente o cartão")
    public void desbloquearManualmente() {
        operacao = () -> servico.desbloquear(cartao);
    }

    @Então("o cartão continua bloqueado pela fatura")
    public void continuaBloqueadoPelaFatura() {
        assertThrows(IllegalStateException.class, operacao::run);
        assertEquals(CartaoCredito.Situacao.BLOQUEADO, cartao.getSituacao());
    }

    private AutorizacaoCompra autorizar(String valor, Canal canal, Optional<CartaoVirtual> virtual) {
        return cartao.autorizarCompra(new AutorizacaoCompraIdentificador(UUID.randomUUID().toString()), dinheiro(valor),
                canal, virtual, AGORA, AGORA.plusMinutes(15).toInstant(), dinheiro("200.00"), false,
                BigDecimal.ZERO, List.of());
    }

    private static CartaoCredito criar(BigDecimal limite, YearMonth validade) {
        return new CartaoCredito(new CartaoCreditoIdentificador(UUID.randomUUID().toString()), TITULAR, CONTA,
                "Análise aprovada", validade, limite, canais(limite));
    }

    private static LimitesPorCanal canais(BigDecimal limite) { return new LimitesPorCanal(limite, limite, limite); }

    private static BigDecimal dinheiro(String valor) { return new BigDecimal(valor); }
}
