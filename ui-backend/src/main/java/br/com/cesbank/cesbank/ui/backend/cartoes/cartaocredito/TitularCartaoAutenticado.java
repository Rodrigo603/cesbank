package br.com.cesbank.cesbank.ui.backend.cartoes.cartaocredito;

import java.util.Optional;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.spi.IClienteOperacoesConsulta;
import dev.sauloaraujo.d5.framework.dominio.spi.ISegurancaServico;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public final class TitularCartaoAutenticado {
    private final ISegurancaServico seguranca;
    private final Optional<IClienteOperacoesConsulta> identidade;
    private final boolean local;
    private final String usuarioLocal;
    private final String clienteLocal;

    public TitularCartaoAutenticado(ISegurancaServico seguranca, Optional<IClienteOperacoesConsulta> identidade,
            boolean local, String usuarioLocal, String clienteLocal) {
        this.seguranca = seguranca;
        this.identidade = identidade;
        this.local = local;
        this.usuarioLocal = usuarioLocal;
        this.clienteLocal = clienteLocal;
    }

    public String usuario() {
        return seguranca.getUsuario();
    }

    public String exigir() {
        var usuario = usuario();
        if (identidade.isPresent()) {
            return IClienteOperacoesConsulta.exigir(identidade);
        }
        if (local && usuario.equals(usuarioLocal) && clienteLocal.matches("[0-9]{1,18}")) {
            return clienteLocal;
        }
        throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "O usuário autenticado ainda não está vinculado a um cliente para cartões.");
    }
}
