package br.com.cesbank.cesbank.dominio.operacoesbancarias.rejeicaoboleto;

import static java.util.Objects.requireNonNull;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.apache.commons.lang3.Validate;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.BoletoAutorizacoes;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.IntegracaoBoletoIndisponivelExcecao;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.Boleto;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.BoletoIdentificador;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.spi.IBoletoRepositorio;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.spi.IRegistroCobrancaBoleto;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.spi.ITransacaoBoleto;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.rejeicaoboleto.RejeicaoBoleto.RecursoBeneficiario;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.rejeicaoboleto.spi.IAvisoRejeicaoBoleto;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.rejeicaoboleto.spi.IRejeicaoBoletoRepositorio;

import dev.sauloaraujo.d5.framework.dominio.impl.AgregadoServicoAbstrato;
import dev.sauloaraujo.d5.framework.dominio.spi.ISegurancaServico;

public final class RejeicaoBoletoServico extends
        AgregadoServicoAbstrato<RejeicaoBoletoIdentificador, RejeicaoBoleto, BoletoAutorizacoes<RejeicaoBoleto>> {
    public static final String INEXISTENTE_MODELO = "Rejeição de boleto %s não encontrada.";

    @Override
    public BoletoAutorizacoes<RejeicaoBoleto> criarAutorizacoes(Optional<RejeicaoBoletoIdentificador> identificador) {
        requireNonNull(identificador);
        return BoletoAutorizacoes.criar(getSegurancaServico(), false);
    }

    private final IBoletoRepositorio boletos;
    private final IRejeicaoBoletoRepositorio rejeicoes;
    private final Optional<IRegistroCobrancaBoleto> registro;
    private final PublicadorBoletoRejeitado eventos;
    private final ITransacaoBoleto transacao;

    public RejeicaoBoletoServico(ISegurancaServico seguranca, IBoletoRepositorio boletos,
            IRejeicaoBoletoRepositorio rejeicoes, Optional<IRegistroCobrancaBoleto> registro,
            Optional<IAvisoRejeicaoBoleto> avisos, ITransacaoBoleto transacao) {
        super(seguranca, rejeicoes, "Rejeição de boleto %s existente.", INEXISTENTE_MODELO);
        this.boletos = requireNonNull(boletos);
        this.rejeicoes = requireNonNull(rejeicoes);
        this.registro = requireNonNull(registro);
        this.eventos = new PublicadorBoletoRejeitado(List.of(new AvisoBeneficiarioObservador(avisos)));
        this.transacao = requireNonNull(transacao);
    }

    public RejeicaoBoleto rejeitar(BoletoIdentificador identificador, String cliente, String motivo,
            LocalDate data, LocalDate prazoRecurso) {
        validarAutorizacao(Optional.empty(), BoletoAutorizacoes::getOperar);
        requireNonNull(identificador);
        return transacao.executar(() -> {
            var boleto = boletos.bloquearPorIdentificador(identificador);
            registro().validarPagador(identificador, cliente);
            var id = new RejeicaoBoletoIdentificador(UUID.randomUUID().toString());
            var rejeicao = new RejeicaoBoleto(id, motivo, data, prazoRecurso);
            boleto.rejeitar(id);
            rejeicoes.incluir(rejeicao);
            boletos.alterar(boleto);
            eventos.publicar(new BoletoRejeitado(identificador, id));
            return rejeicao;
        });
    }

    public RejeicaoBoleto recorrer(BoletoIdentificador identificador, String beneficiario,
            RecursoBeneficiario recurso) {
        validarAutorizacao(Optional.empty(), BoletoAutorizacoes::getOperar);
        requireNonNull(identificador);
        requireNonNull(recurso);
        return transacao.executar(() -> {
            var boleto = boletos.bloquearPorIdentificador(identificador);
            registro().validarBeneficiario(identificador, beneficiario);
            var rejeicao = buscarRejeicao(boleto);
            rejeicao.registrarRecurso(recurso);
            rejeicoes.alterar(rejeicao);
            return rejeicao;
        });
    }

    public RecursoBeneficiario consultarEvidencias(BoletoIdentificador identificador, String cliente) {
        validarAutorizacao(Optional.empty(), BoletoAutorizacoes::getOperar);
        var boleto = boletos.buscarPorIdentificador(requireNonNull(identificador));
        registro().validarPagador(identificador, cliente);
        return buscarRejeicao(boleto).getRecurso()
                .orElseThrow(() -> new IllegalStateException("Ainda não há recurso para este boleto."));
    }

    public RejeicaoBoleto manter(BoletoIdentificador identificador, String cliente) {
        validarAutorizacao(Optional.empty(), BoletoAutorizacoes::getOperar);
        requireNonNull(identificador);
        return transacao.executar(() -> {
            var boleto = boletos.bloquearPorIdentificador(identificador);
            registro().validarPagador(identificador, cliente);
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
            if (rejeicao.getSituacao() == RejeicaoBoleto.Situacao.AGUARDANDO_RECURSO
                    && referencia.isAfter(rejeicao.getPrazoRecurso())) {
                rejeicao.encerrarPrazo(referencia);
                rejeicoes.alterar(rejeicao);
            }
            return rejeicao;
        });
    }

    private IRegistroCobrancaBoleto registro() {
        return registro.orElseThrow(() -> new IntegracaoBoletoIndisponivelExcecao(
                "Integração de registro de cobrança indisponível para boletos."));
    }

    private RejeicaoBoleto buscarRejeicao(Boleto boleto) {
        var id = boleto.getRejeicao()
                .orElseThrow(() -> new IllegalStateException("O boleto não possui rejeição."));
        return rejeicoes.buscarPorIdentificador(id);
    }
}
