package br.com.cesbank.cesbank.dominio.operacoesbancarias.rejeicaoboleto;

import static java.util.Objects.requireNonNull;

import java.time.LocalDate;
import java.util.UUID;

import org.apache.commons.lang3.Validate;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.Boleto;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.BoletoIdentificador;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.spi.IBoletoRepositorio;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.spi.IRegistroCobrancaBoleto;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.spi.ITransacaoBoleto;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.rejeicaoboleto.RejeicaoBoleto.RecursoBeneficiario;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.rejeicaoboleto.spi.IAvisoRejeicaoBoleto;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.rejeicaoboleto.spi.IRejeicaoBoletoRepositorio;

public final class RejeicaoBoletoServico {
    private final IBoletoRepositorio boletos;
    private final IRejeicaoBoletoRepositorio rejeicoes;
    private final IRegistroCobrancaBoleto registro;
    private final IAvisoRejeicaoBoleto avisos;
    private final ITransacaoBoleto transacao;

    public RejeicaoBoletoServico(IBoletoRepositorio boletos, IRejeicaoBoletoRepositorio rejeicoes,
            IRegistroCobrancaBoleto registro, IAvisoRejeicaoBoleto avisos, ITransacaoBoleto transacao) {
        this.boletos = requireNonNull(boletos);
        this.rejeicoes = requireNonNull(rejeicoes);
        this.registro = requireNonNull(registro);
        this.avisos = requireNonNull(avisos);
        this.transacao = requireNonNull(transacao);
    }

    public RejeicaoBoleto rejeitar(BoletoIdentificador identificador, String cliente, String motivo,
            LocalDate data, LocalDate prazoRecurso) {
        requireNonNull(identificador);
        return transacao.executar(() -> {
            var boleto = boletos.bloquearPorIdentificador(identificador);
            registro.validarPagador(identificador, cliente);
            var id = new RejeicaoBoletoIdentificador(UUID.randomUUID().toString());
            var rejeicao = new RejeicaoBoleto(id, motivo, data, prazoRecurso);
            boleto.rejeitar(id);
            rejeicoes.incluir(rejeicao);
            boletos.alterar(boleto);
            avisos.registrarAvisoAoBeneficiario(identificador, id);
            return rejeicao;
        });
    }

    public RejeicaoBoleto recorrer(BoletoIdentificador identificador, String beneficiario,
            RecursoBeneficiario recurso) {
        requireNonNull(identificador);
        requireNonNull(recurso);
        return transacao.executar(() -> {
            var boleto = boletos.bloquearPorIdentificador(identificador);
            registro.validarBeneficiario(identificador, beneficiario);
            var rejeicao = buscarRejeicao(boleto);
            rejeicao.registrarRecurso(recurso);
            rejeicoes.alterar(rejeicao);
            return rejeicao;
        });
    }

    public RecursoBeneficiario consultarEvidencias(BoletoIdentificador identificador, String cliente) {
        var boleto = boletos.buscarPorIdentificador(requireNonNull(identificador));
        registro.validarPagador(identificador, cliente);
        return buscarRejeicao(boleto).getRecurso()
                .orElseThrow(() -> new IllegalStateException("Ainda não há recurso para este boleto."));
    }

    public RejeicaoBoleto manter(BoletoIdentificador identificador, String cliente) {
        requireNonNull(identificador);
        return transacao.executar(() -> {
            var boleto = boletos.bloquearPorIdentificador(identificador);
            registro.validarPagador(identificador, cliente);
            var rejeicao = buscarRejeicao(boleto);
            rejeicao.manter();
            rejeicoes.alterar(rejeicao);
            return rejeicao;
        });
    }

    public RejeicaoBoleto encerrarPrazo(BoletoIdentificador identificador, LocalDate referencia) {
        requireNonNull(identificador);
        return transacao.executar(() -> {
            var rejeicao = buscarRejeicao(boletos.bloquearPorIdentificador(identificador));
            rejeicao.encerrarPrazo(referencia);
            rejeicoes.alterar(rejeicao);
            return rejeicao;
        });
    }

    private RejeicaoBoleto buscarRejeicao(Boleto boleto) {
        var id = boleto.getRejeicao()
                .orElseThrow(() -> new IllegalStateException("O boleto não possui rejeição."));
        return rejeicoes.buscarPorIdentificador(id);
    }
}
