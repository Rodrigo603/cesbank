package br.com.cesbank.cesbank.dominio.operacoesbancarias.rejeicaoboleto;

import static java.util.Objects.requireNonNull;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.apache.commons.lang3.Validate;

import dev.sauloaraujo.d5.framework.dominio.IAgregado;
import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;

public final class RejeicaoBoleto implements IAgregado<RejeicaoBoletoIdentificador> {
    public enum Situacao {
        AGUARDANDO_RECURSO, RECORRIDA, MANTIDA, ENCERRADA_POR_PAGAMENTO
    }

    public record RecursoBeneficiario(String justificativa, List<String> anexos, LocalDate data)
            implements IObjetoValor {
        public RecursoBeneficiario {
            Validate.notBlank(justificativa, "Informe a justificativa do recurso.");
            anexos = List.copyOf(requireNonNull(anexos));
            Validate.notEmpty(anexos, "Anexe pelo menos uma evidência.");
            anexos.forEach(anexo -> Validate.notBlank(anexo, "Informe uma referência para cada anexo."));
            requireNonNull(data);
        }
    }

    private final RejeicaoBoletoIdentificador identificador;
    private final String motivo;
    private final LocalDate data;
    private final LocalDate prazoRecurso;
    private Situacao situacao = Situacao.AGUARDANDO_RECURSO;
    private Optional<RecursoBeneficiario> recurso = Optional.empty();

    public RejeicaoBoleto(RejeicaoBoletoIdentificador identificador, String motivo, LocalDate data, LocalDate prazoRecurso) {
        this.identificador = requireNonNull(identificador);
        this.motivo = Validate.notBlank(motivo, "Informe o motivo da rejeição.");
        this.data = requireNonNull(data);
        this.prazoRecurso = requireNonNull(prazoRecurso);
        Validate.isTrue(!prazoRecurso.isBefore(data), "O prazo do recurso não pode anteceder a rejeição.");
    }

    public static RejeicaoBoleto restaurar(RejeicaoBoletoIdentificador identificador, String motivo, LocalDate data,
            LocalDate prazoRecurso, Situacao situacao, Optional<RecursoBeneficiario> recurso) {
        var rejeicao = new RejeicaoBoleto(identificador, motivo, data, prazoRecurso);
        requireNonNull(situacao);
        requireNonNull(recurso).ifPresent(rejeicao::registrarRecurso);
        Validate.isTrue(situacao != Situacao.AGUARDANDO_RECURSO || recurso.isEmpty(),
                "A rejeição com recurso não pode estar aguardando.");
        Validate.isTrue((situacao != Situacao.RECORRIDA && situacao != Situacao.ENCERRADA_POR_PAGAMENTO)
                || recurso.isPresent(), "A situação da rejeição exige um recurso registrado.");
        rejeicao.situacao = situacao;
        return rejeicao;
    }

    public void registrarRecurso(RecursoBeneficiario recurso) {
        Validate.isTrue(!recurso.data().isBefore(data) && !recurso.data().isAfter(prazoRecurso),
                "O recurso deve ser apresentado dentro do prazo.");
        Validate.validState(situacao == Situacao.AGUARDANDO_RECURSO, "A rejeição não está aguardando um recurso.");
        this.recurso = Optional.of(recurso);
        situacao = Situacao.RECORRIDA;
    }

    public void manter() {
        Validate.validState(situacao == Situacao.RECORRIDA, "Não há recurso para decidir.");
        situacao = Situacao.MANTIDA;
    }

    public void encerrarPrazo(LocalDate referencia) {
        requireNonNull(referencia);
        Validate.validState(situacao == Situacao.AGUARDANDO_RECURSO && referencia.isAfter(prazoRecurso),
                "O prazo para um recurso ainda não apresentado precisa ter terminado.");
        situacao = Situacao.MANTIDA;
    }

    public void encerrarPorPagamento() {
        Validate.validState(situacao == Situacao.RECORRIDA, "Não há recurso para aceitar.");
        situacao = Situacao.ENCERRADA_POR_PAGAMENTO;
    }

    @Override
    public Optional<RejeicaoBoletoIdentificador> getIdentificador() {
        return Optional.of(identificador);
    }

    public String getMotivo() { return motivo; }
    public LocalDate getData() { return data; }
    public LocalDate getPrazoRecurso() { return prazoRecurso; }
    public Situacao getSituacao() { return situacao; }
    public Optional<RecursoBeneficiario> getRecurso() { return recurso; }
}
