package br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto;

import br.com.cesbank.cesbank.dominio.Autorizacao;
import dev.sauloaraujo.d5.framework.dominio.IAgregado;
import dev.sauloaraujo.d5.framework.dominio.impl.AgregadoAutorizacoes;
import dev.sauloaraujo.d5.framework.dominio.spi.ISegurancaServico;

public final class BoletoAutorizacoes<A extends IAgregado<?>> extends AgregadoAutorizacoes<A> {
    private final boolean operar;

    private BoletoAutorizacoes(boolean pesquisar, boolean operar) {
        super(false, pesquisar, false, false);
        this.operar = operar;
    }

    public static <A extends IAgregado<?>> BoletoAutorizacoes<A> criar(
            ISegurancaServico seguranca, boolean pesquisaGlobal) {
        boolean permitido = seguranca.possuiAutorizacao(Autorizacao.USUARIO.name())
                || seguranca.possuiAutorizacao(Autorizacao.ADMINISTRADOR.name());
        return new BoletoAutorizacoes<>(pesquisaGlobal && permitido, permitido);
    }

    public boolean getOperar() {
        return operar;
    }
}
