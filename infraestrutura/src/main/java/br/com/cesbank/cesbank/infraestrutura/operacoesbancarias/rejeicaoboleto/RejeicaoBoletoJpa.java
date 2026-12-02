package br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.rejeicaoboleto;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.jspecify.annotations.Nullable;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.rejeicaoboleto.RejeicaoBoleto;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.rejeicaoboleto.RejeicaoBoleto.RecursoBeneficiario;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.rejeicaoboleto.RejeicaoBoleto.Situacao;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.rejeicaoboleto.RejeicaoBoletoIdentificador;
import dev.sauloaraujo.d5.framework.infraestrutura.IAgregadoJpa;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Entity
@Table(name = "REB_REJEICAO_BOLETO")
public class RejeicaoBoletoJpa implements IAgregadoJpa<RejeicaoBoleto> {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "REB_ID", updatable = false)
    private @Nullable Long chave;

    @Column(name = "REB_IDENTIFICADOR", unique = true, updatable = false)
    @NotNull
    @Size(max = RejeicaoBoletoIdentificador.TAMANHO)
    private String identificador;

    @Column(name = "REB_MOTIVO", columnDefinition = "text", updatable = false)
    @NotNull
    private String motivo;

    @Column(name = "REB_DATA", updatable = false)
    @NotNull
    private LocalDate data;

    @Column(name = "REB_PRAZO_RECURSO", updatable = false)
    @NotNull
    private LocalDate prazoRecurso;

    @Enumerated(EnumType.STRING)
    @Column(name = "REB_SITUACAO", length = 30)
    @NotNull
    private Situacao situacao;

    @Column(name = "REB_JUSTIFICATIVA_RECURSO", columnDefinition = "text")
    private @Nullable String justificativa;

    @Column(name = "REB_DATA_RECURSO")
    private @Nullable LocalDate dataRecurso;

    @ElementCollection
    @CollectionTable(name = "ARB_ANEXO_RECURSO_BOLETO", joinColumns = @JoinColumn(name = "REB_ID"))
    @OrderColumn(name = "ARB_INDICE")
    @Column(name = "ARB_REFERENCIA", columnDefinition = "text", nullable = false)
    private List<String> anexos = new ArrayList<>();

    protected RejeicaoBoletoJpa() {
    }

    public RejeicaoBoletoJpa(@Nullable Long chave, RejeicaoBoleto rejeicao) {
        this.chave = chave;
        identificador = rejeicao.getIdentificador().orElseThrow().toString();
        motivo = rejeicao.getMotivo();
        data = rejeicao.getData();
        prazoRecurso = rejeicao.getPrazoRecurso();
        situacao = rejeicao.getSituacao();
        rejeicao.getRecurso().ifPresent(recurso -> {
            justificativa = recurso.justificativa();
            dataRecurso = recurso.data();
            anexos.addAll(recurso.anexos());
        });
    }

    public String getIdentificador() {
        return identificador;
    }

    RejeicaoBoleto paraDominio() {
        var recurso = Optional.ofNullable(justificativa)
                .map(texto -> new RecursoBeneficiario(texto, anexos, Objects.requireNonNull(dataRecurso)));
        return RejeicaoBoleto.restaurar(new RejeicaoBoletoIdentificador(identificador), motivo, data,
                prazoRecurso, situacao, recurso);
    }
}
