package br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto;

import static java.util.Objects.requireNonNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import org.apache.commons.lang3.Validate;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.BoletoIdentificador;

import dev.sauloaraujo.d5.framework.dominio.IAgregado;
import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;

/** Registro de uma liquidação confirmada. O débito é coordenado pelo caso de uso. */
public final class PagamentoBoleto implements IAgregado<PagamentoBoletoIdentificador> {
    public record ContaOriginal(String agencia, String numero, String titular) implements IObjetoValor {
        public ContaOriginal {
            Validate.notBlank(agencia, "Informe a agência original.");
            Validate.notBlank(numero, "Informe o número da conta original.");
            Validate.notBlank(titular, "Informe o titular original.");
        }
    }

    public record Valores(BigDecimal nominal, BigDecimal multa, BigDecimal juros, BigDecimal desconto)
            implements IObjetoValor {
        public Valores {
            nominal = emCentavos(nominal);
            multa = emCentavos(multa);
            juros = emCentavos(juros);
            desconto = emCentavos(desconto);
            Validate.isTrue(nominal.signum() > 0 && nominal.add(multa).add(juros).compareTo(desconto) > 0,
                    "O pagamento deve ter valor positivo.");
        }

        private static BigDecimal emCentavos(BigDecimal valor) {
            requireNonNull(valor);
            Validate.isTrue(valor.signum() >= 0 && valor.stripTrailingZeros().scale() <= 2,
                    "Use valores não negativos e exatos em centavos.");
            return valor.setScale(2);
        }

        public BigDecimal total() {
            return nominal.add(multa).add(juros).subtract(desconto);
        }
    }

    private final PagamentoBoletoIdentificador identificador;
    private final BoletoIdentificador boleto;
    private final String contaPagadora;
    private final Valores valores;
    private final LocalDate dataLiquidacao;
    private final String codigoAutenticacao;
    private final Optional<ContaOriginal> contaOriginal;

    public PagamentoBoleto(PagamentoBoletoIdentificador identificador, BoletoIdentificador boleto,
            String contaPagadora, Valores valores, LocalDate dataLiquidacao, String codigoAutenticacao) {
        this(identificador, boleto, contaPagadora, valores, dataLiquidacao, codigoAutenticacao, Optional.empty());
    }

    public PagamentoBoleto(PagamentoBoletoIdentificador identificador, BoletoIdentificador boleto,
            String contaPagadora, Valores valores, LocalDate dataLiquidacao, String codigoAutenticacao,
            Optional<ContaOriginal> contaOriginal) {
        this.identificador = requireNonNull(identificador);
        this.boleto = requireNonNull(boleto);
        this.contaPagadora = Validate.notBlank(contaPagadora, "Informe a conta pagadora.");
        this.valores = requireNonNull(valores);
        this.dataLiquidacao = requireNonNull(dataLiquidacao);
        this.codigoAutenticacao = Validate.notBlank(codigoAutenticacao, "Informe o código de autenticação.");
        this.contaOriginal = requireNonNull(contaOriginal);
    }

    @Override
    public Optional<PagamentoBoletoIdentificador> getIdentificador() {
        return Optional.of(identificador);
    }

    public BoletoIdentificador getBoleto() { return boleto; }
    public String getContaPagadora() { return contaPagadora; }
    public Valores getValores() { return valores; }
    public BigDecimal getValorNominal() { return valores.nominal(); }
    public BigDecimal getValorPago() { return valores.total(); }
    public LocalDate getDataLiquidacao() { return dataLiquidacao; }
    public String getCodigoAutenticacao() { return codigoAutenticacao; }
    public Optional<ContaOriginal> getContaOriginal() { return contaOriginal; }

    PagamentoBoleto comContaOriginal(ContaOriginal conta) {
        return new PagamentoBoleto(identificador, boleto, contaPagadora, valores, dataLiquidacao,
                codigoAutenticacao, Optional.of(conta));
    }
}
