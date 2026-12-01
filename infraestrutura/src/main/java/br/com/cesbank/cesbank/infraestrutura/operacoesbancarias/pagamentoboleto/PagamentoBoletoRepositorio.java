package br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.pagamentoboleto;

import static java.util.Objects.requireNonNull;

import org.springframework.transaction.annotation.Transactional;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.BoletoIdentificador;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.PagamentoBoleto;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.PagamentoBoletoIdentificador;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.spi.IPagamentoBoletoRepositorio;
import br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.boleto.IBoletoRepositorioJpa;
import dev.sauloaraujo.d5.framework.infraestrutura.AgregadoRepositorioAbstrato;

@Transactional
public class PagamentoBoletoRepositorio
        extends AgregadoRepositorioAbstrato<PagamentoBoletoIdentificador, PagamentoBoleto, String, PagamentoBoletoJpa>
        implements IPagamentoBoletoRepositorio {
    private final IPagamentoBoletoRepositorioJpa pagamentos;
    private final IBoletoRepositorioJpa boletos;

    public PagamentoBoletoRepositorio(IPagamentoBoletoRepositorioJpa pagamentos, IBoletoRepositorioJpa boletos) {
        super(pagamentos, "Pagamento de boleto %s não encontrado.");
        this.pagamentos = pagamentos;
        this.boletos = requireNonNull(boletos);
    }

    @Override
    public boolean existePorBoleto(BoletoIdentificador boleto) {
        return pagamentos.buscarIdentificadorPorBoleto(requireNonNull(boleto).toString()).isPresent();
    }

    @Override
    protected PagamentoBoletoJpa paraJpa(PagamentoBoleto pagamento) {
        return new PagamentoBoletoJpa(pagamento, boletos.getReferenceById(pagamento.getBoleto().toString()));
    }

    @Override
    protected PagamentoBoleto paraAgregado(PagamentoBoletoJpa pagamento) {
        return pagamento.paraDominio();
    }

    @Override
    protected String paraIdentificadorJpa(PagamentoBoletoIdentificador identificador) {
        return requireNonNull(identificador).toString();
    }
}
