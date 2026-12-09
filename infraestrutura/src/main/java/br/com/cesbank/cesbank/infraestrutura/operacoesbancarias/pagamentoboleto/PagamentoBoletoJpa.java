package br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.pagamentoboleto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import org.jspecify.annotations.Nullable;

import br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.boleto.BoletoJpa;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.BoletoIdentificador;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.PagamentoBoleto;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.PagamentoBoletoIdentificador;
import dev.sauloaraujo.d5.framework.infraestrutura.IAgregadoJpa;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Entity
@Table(name = "PAB_PAGAMENTO_BOLETO")
public class PagamentoBoletoJpa implements IAgregadoJpa<PagamentoBoleto> {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "PAB_ID", updatable = false)
    private @Nullable Long chave;

    @Column(name = "PAB_IDENTIFICADOR", unique = true, updatable = false)
    @NotNull
    @Size(max = PagamentoBoletoIdentificador.TAMANHO)
    private String identificador;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "BOL_ID", unique = true, updatable = false)
    @NotNull
    private BoletoJpa boleto;

    @Column(name = "PAB_CONTA_PAGADORA", updatable = false)
    @NotNull
    @Size(max = 255)
    private String contaPagadora;

    @Column(name = "PAB_VALOR_NOMINAL", precision = 17, scale = 2, updatable = false)
    @NotNull
    private BigDecimal nominal;

    @Column(name = "PAB_MULTA", precision = 17, scale = 2, updatable = false)
    @NotNull
    private BigDecimal multa;

    @Column(name = "PAB_JUROS", precision = 17, scale = 2, updatable = false)
    @NotNull
    private BigDecimal juros;

    @Column(name = "PAB_DESCONTO", precision = 17, scale = 2, updatable = false)
    @NotNull
    private BigDecimal desconto;

    @Column(name = "PAB_DATA_LIQUIDACAO", updatable = false)
    @NotNull
    private LocalDate dataLiquidacao;

    @Column(name = "PAB_CODIGO_AUTENTICACAO", unique = true, updatable = false)
    @NotNull
    @Size(max = 255)
    private String codigoAutenticacao;

    @Column(name = "PAB_AGENCIA_ORIGINAL", length = 4, updatable = false)
    private @Nullable String agenciaOriginal;

    @Column(name = "PAB_NUMERO_CONTA_ORIGINAL", length = 20, updatable = false)
    private @Nullable String numeroContaOriginal;

    @Column(name = "PAB_TITULAR_ORIGINAL", length = 200, updatable = false)
    private @Nullable String titularOriginal;

    protected PagamentoBoletoJpa() {
    }

    public PagamentoBoletoJpa(@Nullable Long chave, PagamentoBoleto pagamento, BoletoJpa boleto) {
        this.chave = chave;
        identificador = pagamento.getIdentificador().orElseThrow().toString();
        this.boleto = boleto;
        contaPagadora = pagamento.getContaPagadora();
        var valores = pagamento.getValores();
        nominal = valores.nominal();
        multa = valores.multa();
        juros = valores.juros();
        desconto = valores.desconto();
        dataLiquidacao = pagamento.getDataLiquidacao();
        codigoAutenticacao = pagamento.getCodigoAutenticacao();
        pagamento.getContaOriginal().ifPresent(conta -> {
            agenciaOriginal = conta.agencia();
            numeroContaOriginal = conta.numero();
            titularOriginal = conta.titular();
        });
    }

    PagamentoBoleto paraDominio() {
        var original = agenciaOriginal == null || numeroContaOriginal == null || titularOriginal == null
                ? Optional.<PagamentoBoleto.ContaOriginal>empty()
                : Optional.of(new PagamentoBoleto.ContaOriginal(agenciaOriginal, numeroContaOriginal, titularOriginal));
        return new PagamentoBoleto(new PagamentoBoletoIdentificador(identificador),
                new BoletoIdentificador(boleto.getIdentificador()), contaPagadora,
                new PagamentoBoleto.Valores(nominal, multa, juros, desconto), dataLiquidacao, codigoAutenticacao, original);
    }
}
