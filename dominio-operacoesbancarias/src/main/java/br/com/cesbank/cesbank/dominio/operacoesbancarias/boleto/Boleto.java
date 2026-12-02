package br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto;

import static java.util.Objects.requireNonNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import org.apache.commons.lang3.Validate;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.PagamentoBoleto;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.PagamentoBoletoIdentificador;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.rejeicaoboleto.RejeicaoBoleto;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.rejeicaoboleto.RejeicaoBoletoIdentificador;

import dev.sauloaraujo.d5.framework.dominio.IAgregado;

public final class Boleto implements IAgregado<BoletoIdentificador> {
    public enum Situacao {
        EM_ABERTO, REJEITADO, LIQUIDADO
    }

    private final BoletoIdentificador identificador;
    private final LinhaDigitavel linhaDigitavel;
    private final String beneficiario;
    private final BigDecimal valorNominal;
    private final LocalDate vencimento;
    private Optional<RejeicaoBoletoIdentificador> rejeicao = Optional.empty();
    private Optional<PagamentoBoletoIdentificador> pagamento = Optional.empty();

    public Boleto(BoletoIdentificador identificador, String linhaDigitavel, String beneficiario,
            BigDecimal valorNominal, LocalDate vencimento) {
        this.identificador = requireNonNull(identificador);
        this.linhaDigitavel = new LinhaDigitavel(linhaDigitavel);
        this.beneficiario = Validate.notBlank(beneficiario, "Informe o beneficiário.");
        this.valorNominal = validarValorNominal(valorNominal);
        Validate.isTrue(this.linhaDigitavel.valorNominal().orElse(this.valorNominal)
                .compareTo(this.valorNominal) == 0, "BoletoInvalido: valor nominal incompatível com o código.");
        this.vencimento = this.linhaDigitavel.resolverVencimento(vencimento);
    }

    public static Boleto restaurar(BoletoIdentificador identificador, String linhaDigitavel, String beneficiario,
            BigDecimal valorNominal, LocalDate vencimento, Optional<RejeicaoBoletoIdentificador> rejeicao,
            Optional<PagamentoBoletoIdentificador> pagamento) {
        var boleto = new Boleto(identificador, linhaDigitavel, beneficiario, valorNominal, vencimento);
        boleto.rejeicao = requireNonNull(rejeicao);
        boleto.pagamento = requireNonNull(pagamento);
        return boleto;
    }

    private static BigDecimal validarValorNominal(BigDecimal valor) {
        requireNonNull(valor);
        Validate.isTrue(valor.signum() > 0 && valor.stripTrailingZeros().scale() <= 2,
                "O valor nominal deve ser positivo e exato em centavos.");
        return valor.setScale(2);
    }

    public void rejeitar(RejeicaoBoletoIdentificador rejeicao) {
        requireNonNull(rejeicao);
        Validate.validState(getSituacao() == Situacao.EM_ABERTO, "Somente um boleto em aberto pode ser rejeitado.");
        this.rejeicao = Optional.of(rejeicao);
    }

    public void registrarLiquidacao(PagamentoBoleto pagamento) {
        validarPagamento(pagamento);
        Validate.validState(getSituacao() == Situacao.EM_ABERTO, "O boleto não está em aberto.");
        this.pagamento = pagamento.getIdentificador();
    }

    public void registrarLiquidacaoAposRecurso(PagamentoBoleto pagamento, RejeicaoBoleto rejeicaoRecorrida) {
        validarPagamento(pagamento);
        requireNonNull(rejeicaoRecorrida);
        Validate.isTrue(rejeicao.equals(rejeicaoRecorrida.getIdentificador()), "O recurso pertence a outra rejeição.");
        Validate.validState(getSituacao() == Situacao.REJEITADO
                && rejeicaoRecorrida.getSituacao() == RejeicaoBoleto.Situacao.RECORRIDA,
                "A rejeição não possui um recurso que permita o pagamento.");
        this.pagamento = pagamento.getIdentificador();
    }

    private void validarPagamento(PagamentoBoleto pagamento) {
        requireNonNull(pagamento);
        Validate.isTrue(identificador.equals(pagamento.getBoleto()), "O pagamento pertence a outro boleto.");
        Validate.isTrue(valorNominal.compareTo(pagamento.getValorNominal()) == 0,
                "O pagamento deve preservar o valor nominal do boleto.");
    }

    public Situacao getSituacao() {
        if (pagamento.isPresent()) {
            return Situacao.LIQUIDADO;
        }
        return rejeicao.isPresent() ? Situacao.REJEITADO : Situacao.EM_ABERTO;
    }

    @Override
    public Optional<BoletoIdentificador> getIdentificador() {
        return Optional.of(identificador);
    }

    public String getLinhaDigitavel() { return linhaDigitavel.toString(); }
    public String getBeneficiario() { return beneficiario; }
    public BigDecimal getValorNominal() { return valorNominal; }
    public LocalDate getVencimento() { return vencimento; }
    public Optional<PagamentoBoletoIdentificador> getPagamento() { return pagamento; }
    public Optional<RejeicaoBoletoIdentificador> getRejeicao() { return rejeicao; }
}
