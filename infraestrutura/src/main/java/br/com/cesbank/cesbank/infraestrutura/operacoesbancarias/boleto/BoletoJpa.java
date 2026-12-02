package br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.boleto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import org.jspecify.annotations.Nullable;

import br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.rejeicaoboleto.RejeicaoBoletoJpa;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.Boleto;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.BoletoIdentificador;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.LinhaDigitavel;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.PagamentoBoletoIdentificador;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.rejeicaoboleto.RejeicaoBoletoIdentificador;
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
@Table(name = "BOL_BOLETO")
public class BoletoJpa implements IAgregadoJpa<Boleto> {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "BOL_ID", updatable = false)
    private @Nullable Long chave;

    @Column(name = "BOL_IDENTIFICADOR", unique = true, updatable = false)
    @NotNull
    @Size(max = BoletoIdentificador.TAMANHO)
    private String identificador;

    @Column(name = "BOL_LINHA_DIGITAVEL", unique = true, updatable = false)
    @NotNull
    @Size(max = LinhaDigitavel.TAMANHO)
    private String linhaDigitavel;

    @Column(name = "BOL_BENEFICIARIO", updatable = false)
    @NotNull
    @Size(max = 255)
    private String beneficiario;

    @Column(name = "BOL_VALOR_NOMINAL", precision = 17, scale = 2, updatable = false)
    @NotNull
    private BigDecimal valorNominal;

    @Column(name = "BOL_VENCIMENTO", updatable = false)
    @NotNull
    private LocalDate vencimento;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "REB_ID", unique = true)
    private @Nullable RejeicaoBoletoJpa rejeicao;

    protected BoletoJpa() {
    }

    public BoletoJpa(@Nullable Long chave, Boleto boleto, @Nullable RejeicaoBoletoJpa rejeicao) {
        this.chave = chave;
        identificador = boleto.getIdentificador().orElseThrow().toString();
        linhaDigitavel = boleto.getLinhaDigitavel();
        beneficiario = boleto.getBeneficiario();
        valorNominal = boleto.getValorNominal();
        vencimento = boleto.getVencimento();
        this.rejeicao = rejeicao;
    }

    public String getIdentificador() {
        return identificador;
    }

    Boleto paraDominio(Optional<PagamentoBoletoIdentificador> pagamento) {
        var rejeicaoIdentificador = Optional.ofNullable(rejeicao).map(RejeicaoBoletoJpa::getIdentificador)
                .map(RejeicaoBoletoIdentificador::new);
        return Boleto.restaurar(new BoletoIdentificador(identificador), linhaDigitavel, beneficiario,
                valorNominal, vencimento, rejeicaoIdentificador, pagamento);
    }
}
