package br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto;

import static java.util.Objects.requireNonNull;

import java.util.Optional;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.spi.IBoletoRepositorio;

import dev.sauloaraujo.d5.framework.dominio.impl.AgregadoServicoAbstrato;
import dev.sauloaraujo.d5.framework.dominio.spi.ISegurancaServico;

public final class BoletoServico extends
        AgregadoServicoAbstrato<BoletoIdentificador, Boleto, BoletoAutorizacoes<Boleto>> {
    public static final String INEXISTENTE_MODELO = "Boleto %s não encontrado.";

    @Override
    public BoletoAutorizacoes<Boleto> criarAutorizacoes(Optional<BoletoIdentificador> identificador) {
        requireNonNull(identificador);
        return BoletoAutorizacoes.criar(getSegurancaServico(), identificador.isEmpty());
    }

    private final IBoletoRepositorio boletos;

    public BoletoServico(ISegurancaServico seguranca, IBoletoRepositorio boletos) {
        super(seguranca, boletos, "Boleto %s existente.", INEXISTENTE_MODELO);
        this.boletos = requireNonNull(boletos);
    }

    public Boleto consultarPorCodigo(String codigo) {
        validarAutorizacao(Optional.empty(), BoletoAutorizacoes::getOperar);
        return buscarPorCodigo(codigo);
    }

    public Boleto buscarParaExecucao(String codigo) {
        return buscarPorCodigo(codigo);
    }

    private Boleto buscarPorCodigo(String codigo) {
        return boletos.buscarPorLinhaDigitavel(new LinhaDigitavel(codigo));
    }
}
