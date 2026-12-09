package br.com.cesbank.cesbank.dominio.cartoes.cartaocredito;

import static java.util.Objects.requireNonNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Optional;

import org.apache.commons.lang3.Validate;

import br.com.cesbank.cesbank.dominio.cartoes.autorizacaocompra.AutorizacaoCompra;
import br.com.cesbank.cesbank.dominio.cartoes.autorizacaocompra.AutorizacaoCompra.Canal;
import br.com.cesbank.cesbank.dominio.cartoes.autorizacaocompra.AutorizacaoCompraIdentificador;
import br.com.cesbank.cesbank.dominio.cartoes.cartaovirtual.CartaoVirtual;
import br.com.cesbank.cesbank.dominio.cartoes.cartaovirtual.CartaoVirtualIdentificador;

import dev.sauloaraujo.d5.framework.dominio.IAgregado;
import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;

public final class CartaoCredito implements IAgregado<CartaoCreditoIdentificador> {
    public enum Situacao {
        INATIVO, ATIVO, BLOQUEADO, CANCELADO
    }

    public record LimitesPorCanal(BigDecimal presencial, BigDecimal naoPresencial, BigDecimal aproximacao)
            implements IObjetoValor {
        public LimitesPorCanal {
            presencial = emCentavos(presencial);
            naoPresencial = emCentavos(naoPresencial);
            aproximacao = emCentavos(aproximacao);
        }

        BigDecimal para(Canal canal) {
            return switch (canal) {
                case PRESENCIAL -> presencial;
                case NAO_PRESENCIAL -> naoPresencial;
                case APROXIMACAO -> aproximacao;
            };
        }

        void validarContra(BigDecimal limite) {
            Validate.isTrue(presencial.max(naoPresencial).max(aproximacao).compareTo(limite) <= 0,
                    "O limite de um canal não pode exceder o limite total.");
        }
    }

    private final CartaoCreditoIdentificador identificador;
    private final String titular;
    private final String conta;
    private final String criterioEmissao;
    private Situacao situacao = Situacao.INATIVO;
    private YearMonth validade;
    private BigDecimal limiteTotal;
    private LimitesPorCanal limitesPorCanal;

    public CartaoCredito(CartaoCreditoIdentificador identificador, String titular, String conta,
            String criterioEmissao, YearMonth validade, BigDecimal limiteTotal, LimitesPorCanal limitesPorCanal) {
        this(identificador, titular, conta, criterioEmissao, validade, limiteTotal, limitesPorCanal, Situacao.INATIVO);
    }

    public CartaoCredito(CartaoCreditoIdentificador identificador, String titular, String conta,
            String criterioEmissao, YearMonth validade, BigDecimal limiteTotal, LimitesPorCanal limitesPorCanal,
            Situacao situacao) {
        this.identificador = requireNonNull(identificador);
        this.titular = Validate.notBlank(titular, "Informe o titular.");
        this.conta = Validate.notBlank(conta, "Informe a conta.");
        this.criterioEmissao = Validate.notBlank(criterioEmissao, "Registre o critério que fundamentou a emissão.");
        this.validade = requireNonNull(validade);
        this.limiteTotal = emCentavos(limiteTotal);
        this.limitesPorCanal = requireNonNull(limitesPorCanal);
        this.situacao = requireNonNull(situacao);
        limitesPorCanal.validarContra(this.limiteTotal);
    }

    /** A aplicação chama após autenticar o titular e confirmar a definição da senha. */
    public void ativar() {
        Validate.validState(situacao == Situacao.INATIVO, "Somente um cartão inativo pode ser ativado.");
        situacao = Situacao.ATIVO;
    }

    public void bloquear() {
        exigirAtivo();
        situacao = Situacao.BLOQUEADO;
    }

    public void desbloquear() {
        Validate.validState(situacao == Situacao.BLOQUEADO, "Somente um cartão bloqueado pode ser desbloqueado.");
        situacao = Situacao.ATIVO;
    }

    public void cancelar() {
        Validate.validState(situacao != Situacao.CANCELADO, "O cartão já está cancelado.");
        situacao = Situacao.CANCELADO;
    }

    public CartaoVirtual criarVirtual(CartaoVirtualIdentificador id, String numero) {
        var virtual = new CartaoVirtual(id, identificador, numero);
        exigirAtivo();
        return virtual;
    }

    public void configurarLimitesPorCanal(LimitesPorCanal limites) {
        requireNonNull(limites).validarContra(limiteTotal);
        Validate.validState(situacao != Situacao.CANCELADO, "O cartão está cancelado.");
        limitesPorCanal = limites;
    }

    /** A aplicação verifica a aprovação antes de solicitar o aumento do limite. */
    public void aplicarLimiteAprovado(BigDecimal novoLimite, LimitesPorCanal novosLimitesPorCanal, Instant instante,
            BigDecimal utilizadoEmCompras, List<AutorizacaoCompra> autorizacoes) {
        var limite = emCentavos(novoLimite);
        requireNonNull(novosLimitesPorCanal).validarContra(limite);
        var comprometido = limiteTotal.subtract(calcularLimiteDisponivel(instante, utilizadoEmCompras, autorizacoes));
        Validate.validState(situacao != Situacao.CANCELADO, "O cartão está cancelado.");
        Validate.validState(limite.compareTo(comprometido) >= 0,
                "O limite não pode ficar abaixo do valor comprometido.");
        limiteTotal = limite;
        limitesPorCanal = novosLimitesPorCanal;
    }

    public void renovar(YearMonth novaValidade, boolean faturaEmAtraso) {
        Validate.isTrue(requireNonNull(novaValidade).isAfter(validade), "A renovação deve estender a validade.");
        Validate.validState(situacao != Situacao.BLOQUEADO && situacao != Situacao.CANCELADO && !faturaEmAtraso,
                "Este cartão não pode ser renovado.");
        validade = novaValidade;
    }

    /** As autorizações e o saldo em compras vêm da mesma leitura transacional da conta do cartão. */
    public AutorizacaoCompra autorizarCompra(AutorizacaoCompraIdentificador id, BigDecimal valor, Canal canal,
            Optional<CartaoVirtual> virtual, ZonedDateTime solicitadaEm, Instant expiraEm,
            BigDecimal tetoAproximacaoSemSenha, boolean senhaValidada, BigDecimal utilizadoEmCompras,
            List<AutorizacaoCompra> autorizacoes) {
        var instante = requireNonNull(solicitadaEm).toInstant();
        var autorizacao = new AutorizacaoCompra(id, identificador, valor, canal,
                requireNonNull(virtual).map(v -> v.getIdentificador().orElseThrow()), instante, expiraEm);
        var teto = emCentavos(tetoAproximacaoSemSenha);
        var disponivel = calcularLimiteDisponivel(instante, utilizadoEmCompras, autorizacoes);
        virtual.ifPresent(v -> Validate.isTrue(identificador.equals(v.getCartaoCredito()),
                "O cartão virtual pertence a outro cartão de crédito."));

        exigirAtivo();
        Validate.validState(!YearMonth.from(solicitadaEm).isAfter(validade), "O cartão está vencido.");
        Validate.validState(autorizacoes.stream().noneMatch(anterior -> anterior.getIdentificador().equals(Optional.of(id))),
                "Já existe uma autorização com esse identificador.");
        virtual.ifPresent(v -> Validate.validState(!v.isDescartado(), "O cartão virtual foi descartado."));
        Validate.validState(canal != Canal.APROXIMACAO || valor.compareTo(teto) <= 0 || senhaValidada,
                "A compra por aproximação exige validação da senha.");
        Validate.validState(valor.compareTo(limitesPorCanal.para(canal)) <= 0, "O valor excede o limite do canal.");
        Validate.validState(valor.compareTo(disponivel) <= 0, "O limite de crédito disponível é insuficiente.");
        return autorizacao;
    }

    /** O valor em compras inclui as autorizações já confirmadas, descontados os pagamentos aplicados. */
    public BigDecimal calcularLimiteDisponivel(Instant instante, BigDecimal utilizadoEmCompras,
            List<AutorizacaoCompra> autorizacoes) {
        requireNonNull(instante);
        var utilizado = emCentavos(utilizadoEmCompras);
        var reservado = requireNonNull(autorizacoes).stream()
                .map(autorizacao -> {
                    Validate.isTrue(identificador.equals(autorizacao.getCartaoCredito()),
                            "A autorização pertence a outro cartão de crédito.");
                    return autorizacao;
                })
                .filter(autorizacao -> autorizacao.estaReservadaEm(instante))
                .map(AutorizacaoCompra::getValor)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return limiteTotal.subtract(utilizado).subtract(reservado);
    }

    private void exigirAtivo() {
        Validate.validState(situacao == Situacao.ATIVO, "O cartão precisa estar ativo.");
    }

    static BigDecimal emCentavos(BigDecimal valor) {
        requireNonNull(valor);
        Validate.isTrue(valor.signum() >= 0 && valor.stripTrailingZeros().scale() <= 2,
                "Use valores não negativos e exatos em centavos.");
        return valor.setScale(2);
    }

    @Override
    public Optional<CartaoCreditoIdentificador> getIdentificador() {
        return Optional.of(identificador);
    }

    public String getTitular() { return titular; }
    public String getConta() { return conta; }
    public String getCriterioEmissao() { return criterioEmissao; }
    public YearMonth getValidade() { return validade; }
    public BigDecimal getLimiteTotal() { return limiteTotal; }
    public LimitesPorCanal getLimitesPorCanal() { return limitesPorCanal; }
    public Situacao getSituacao() { return situacao; }
}
