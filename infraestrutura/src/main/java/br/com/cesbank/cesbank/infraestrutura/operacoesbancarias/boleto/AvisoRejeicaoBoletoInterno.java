package br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.boleto;

import java.time.LocalDateTime;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.spi.INotificadorCliente;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.BoletoIdentificador;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.rejeicaoboleto.RejeicaoBoletoIdentificador;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.rejeicaoboleto.spi.IAvisoRejeicaoBoleto;
import br.com.cesbank.cesbank.dominio.spi.IRelogio;

@Component
@ConditionalOnProperty("cesbank.boleto.registro-arquivo")
public class AvisoRejeicaoBoletoInterno implements IAvisoRejeicaoBoleto {
    private final RegistroCobrancaBoletoArquivo registro;
    private final INotificadorCliente notificador;

    public AvisoRejeicaoBoletoInterno(RegistroCobrancaBoletoArquivo registro, INotificadorCliente notificador) {
        this.registro = registro;
        this.notificador = notificador;
    }

    @Override
    public void registrarAvisoAoBeneficiario(BoletoIdentificador boleto, RejeicaoBoletoIdentificador rejeicao) {
        notificador.notificar(registro.beneficiarioRegistrado(boleto),
                "Boleto rejeitado. Recurso: /operacoesbancarias/boleto/" + boleto + "/interposicao",
                LocalDateTime.now(IRelogio.FUSO_HORARIO));
    }
}
