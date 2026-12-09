package br.com.cesbank.cesbank.ui.backend.cartoes.cartaocredito;

import java.util.Optional;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.spi.IClienteOperacoesConsulta;
import dev.sauloaraujo.d5.framework.dominio.spi.ISegurancaServico;

public final class TitularCartaoAutenticado {
    private final ISegurancaServico seguranca;
    private final IClienteOperacoesConsulta identidade;

    public TitularCartaoAutenticado(ISegurancaServico seguranca, IClienteOperacoesConsulta identidade) {
        this.seguranca = seguranca;
        this.identidade = identidade;
    }

    public String usuario() {
        return seguranca.getUsuario();
    }

    public String exigir() {
        return IClienteOperacoesConsulta.exigir(Optional.of(identidade));
    }
}
